# Etap 5: Notifier, osobny mikroserwis. Zdarzenia z szyny -> regula -> kolejka SQS (z DLQ) -> Lambda -> mail przez SES.
# Przed `terraform apply` zbuduj paczke: `mvn -pl notifier -am package`.
# Po pierwszym apply AWS wysle na alert_email link weryfikacyjny SES: kliknij go, inaczej maile nie wyjda.

locals {
  notifier_name = "notifier"
  notifier_jar  = "${path.module}/../../notifier/target/notifier-0.1.0-SNAPSHOT.jar"
}

# --- SES: nadawca i odbiorca to ten sam, zweryfikowany adres (konto SES w trybie sandbox) ---
resource "aws_sesv2_email_identity" "alert" {
  email_identity = var.alert_email
}

# --- Kolejki: glowna i DLQ. Po 3 nieudanych probach wiadomosc trafia do DLQ i czeka tam 14 dni ---
resource "aws_sqs_queue" "notifier_dlq" {
  name                      = "${local.notifier_name}-dlq"
  message_retention_seconds = 1209600
}

resource "aws_sqs_queue" "notifier" {
  name                       = local.notifier_name
  visibility_timeout_seconds = 180 # >= 6 x timeout Lambdy (30 s), zalecenie AWS dla SQS -> Lambda
  redrive_policy = jsonencode({
    deadLetterTargetArn = aws_sqs_queue.notifier_dlq.arn
    maxReceiveCount     = 3
  })
}

# --- Regula: tylko zdarzenia o cenach z Price Checkera trafiaja do kolejki Notifiera ---
resource "aws_cloudwatch_event_rule" "price_events_to_notifier" {
  name           = "price-events-to-notifier"
  event_bus_name = aws_cloudwatch_event_bus.main.name
  event_pattern = jsonencode({
    source        = ["pl.flighttracker.price-checker"]
    "detail-type" = ["PriceDropped", "BestTripFound"]
  })
}

resource "aws_cloudwatch_event_target" "price_events_to_notifier" {
  rule           = aws_cloudwatch_event_rule.price_events_to_notifier.name
  event_bus_name = aws_cloudwatch_event_bus.main.name
  arn            = aws_sqs_queue.notifier.arn
}

data "aws_iam_policy_document" "notifier_queue" {
  statement {
    actions   = ["sqs:SendMessage"]
    resources = [aws_sqs_queue.notifier.arn]
    principals {
      type        = "Service"
      identifiers = ["events.amazonaws.com"]
    }
    condition {
      test     = "ArnEquals"
      variable = "aws:SourceArn"
      values   = [aws_cloudwatch_event_rule.price_events_to_notifier.arn]
    }
  }
}

resource "aws_sqs_queue_policy" "notifier" {
  queue_url = aws_sqs_queue.notifier.id
  policy    = data.aws_iam_policy_document.notifier_queue.json
}

# --- Wlasna baza Notifiera: obsluzone zdarzenia (idempotencja, TTL 30 dni) i ostatnie ceny najlepszej pary ---
resource "aws_dynamodb_table" "notifications" {
  name         = "notifications"
  billing_mode = "PAY_PER_REQUEST"
  hash_key     = "pk"

  attribute {
    name = "pk"
    type = "S"
  }

  ttl {
    attribute_name = "expiresAt"
    enabled        = true
  }
}

# --- Lambda ---
resource "aws_cloudwatch_log_group" "notifier" {
  name              = "/aws/lambda/${local.notifier_name}"
  retention_in_days = 7
}

resource "aws_iam_role" "notifier" {
  name               = "${local.notifier_name}-role"
  assume_role_policy = data.aws_iam_policy_document.lambda_assume.json
}

data "aws_iam_policy_document" "notifier" {
  statement {
    sid       = "WriteOwnLogs"
    actions   = ["logs:CreateLogStream", "logs:PutLogEvents"]
    resources = ["${aws_cloudwatch_log_group.notifier.arn}:*"]
  }

  statement {
    sid       = "ReadQueue"
    actions   = ["sqs:ReceiveMessage", "sqs:DeleteMessage", "sqs:GetQueueAttributes"]
    resources = [aws_sqs_queue.notifier.arn]
  }

  statement {
    sid       = "OwnTable"
    actions   = ["dynamodb:GetItem", "dynamodb:PutItem"]
    resources = [aws_dynamodb_table.notifications.arn]
  }

  statement {
    sid       = "SendMail"
    actions   = ["ses:SendEmail"]
    resources = [aws_sesv2_email_identity.alert.arn]
  }
}

resource "aws_iam_role_policy" "notifier" {
  name   = "${local.notifier_name}-policy"
  role   = aws_iam_role.notifier.id
  policy = data.aws_iam_policy_document.notifier.json
}

resource "aws_lambda_function" "notifier" {
  function_name    = local.notifier_name
  role             = aws_iam_role.notifier.arn
  runtime          = "java21"
  architectures    = ["arm64"]
  handler          = "pl.flighttracker.notifier.NotifierHandler::handleRequest"
  filename         = local.notifier_jar
  source_code_hash = filebase64sha256(local.notifier_jar)
  memory_size      = 512
  timeout          = 30
  publish          = true

  snap_start {
    apply_on = "PublishedVersions"
  }

  environment {
    variables = {
      NOTIFICATIONS_TABLE  = aws_dynamodb_table.notifications.name
      MAIL_FROM            = var.alert_email
      MAIL_TO              = var.alert_email
      ALERT_MODE           = var.alert_rule.mode
      MIN_DROP_PER_PERSON  = tostring(var.alert_rule.min_drop_per_person)
      THRESHOLD_PER_PERSON = tostring(var.alert_rule.threshold_per_person)
    }
  }

  depends_on = [aws_cloudwatch_log_group.notifier, aws_iam_role_policy.notifier]
}

resource "aws_lambda_alias" "notifier_live" {
  name             = "live"
  function_name    = aws_lambda_function.notifier.function_name
  function_version = aws_lambda_function.notifier.version
}

# SQS -> Lambda: do 10 wiadomosci naraz; nieudane wracaja pojedynczo (ReportBatchItemFailures), reszta jest usuwana.
resource "aws_lambda_event_source_mapping" "notifier" {
  event_source_arn        = aws_sqs_queue.notifier.arn
  function_name           = aws_lambda_alias.notifier_live.arn
  batch_size              = 10
  function_response_types = ["ReportBatchItemFailures"]
}
