# Etap 3: Price Checker jako Lambda uruchamiana raz dziennie.
# Przed `terraform apply` zbuduj paczke: `mvn -pl price-checker -am package` (w katalogu glownym repo).

locals {
  price_checker_name = "ps-price-checker"
  price_checker_jar  = "${path.module}/../../price-checker/target/price-checker-0.1.0-SNAPSHOT.jar"
}

# --- Logi: wlasna grupa z krotka retencja, zeby logi nie rosly w nieskonczonosc ---
resource "aws_cloudwatch_log_group" "price_checker" {
  name              = "/aws/lambda/${local.price_checker_name}"
  retention_in_days = 7
}

# --- Rola IAM Lambdy: na razie moze tylko pisac logi (najmniejsze uprawnienia) ---
data "aws_iam_policy_document" "lambda_assume" {
  statement {
    actions = ["sts:AssumeRole"]
    principals {
      type        = "Service"
      identifiers = ["lambda.amazonaws.com"]
    }
  }
}

resource "aws_iam_role" "price_checker" {
  name               = "${local.price_checker_name}-role"
  assume_role_policy = data.aws_iam_policy_document.lambda_assume.json
}

data "aws_iam_policy_document" "price_checker" {
  statement {
    sid       = "WriteOwnLogs"
    actions   = ["logs:CreateLogStream", "logs:PutLogEvents"]
    resources = ["${aws_cloudwatch_log_group.price_checker.arn}:*"]
  }
}

resource "aws_iam_role_policy" "price_checker" {
  name   = "${local.price_checker_name}-policy"
  role   = aws_iam_role.price_checker.id
  policy = data.aws_iam_policy_document.price_checker.json
}

# --- Sama funkcja ---
resource "aws_lambda_function" "price_checker" {
  function_name    = local.price_checker_name
  role             = aws_iam_role.price_checker.arn
  runtime          = "java21"
  architectures    = ["arm64"] # Graviton: ok. 20% taniej niz x86
  handler          = "pl.psprice.checker.CheckPricesHandler::handleRequest"
  filename         = local.price_checker_jar
  source_code_hash = filebase64sha256(local.price_checker_jar)
  memory_size      = 512
  timeout          = 120
  publish          = true # SnapStart dziala tylko na opublikowanych wersjach

  snap_start {
    apply_on = "PublishedVersions"
  }

  environment {
    variables = {
      GAME_IDS    = join(",", var.game_ids)
      REGION_CODE = var.store_region
    }
  }

  depends_on = [aws_cloudwatch_log_group.price_checker, aws_iam_role_policy.price_checker]
}

# Alias "live" zawsze wskazuje najnowsza opublikowana wersje; harmonogram wywoluje alias.
resource "aws_lambda_alias" "price_checker_live" {
  name             = "live"
  function_name    = aws_lambda_function.price_checker.function_name
  function_version = aws_lambda_function.price_checker.version
}

# --- Harmonogram: codziennie o 9:00 czasu polskiego ---
data "aws_iam_policy_document" "scheduler_assume" {
  statement {
    actions = ["sts:AssumeRole"]
    principals {
      type        = "Service"
      identifiers = ["scheduler.amazonaws.com"]
    }
  }
}

resource "aws_iam_role" "price_checker_scheduler" {
  name               = "${local.price_checker_name}-scheduler-role"
  assume_role_policy = data.aws_iam_policy_document.scheduler_assume.json
}

data "aws_iam_policy_document" "price_checker_scheduler" {
  statement {
    actions   = ["lambda:InvokeFunction"]
    resources = [aws_lambda_alias.price_checker_live.arn]
  }
}

resource "aws_iam_role_policy" "price_checker_scheduler" {
  name   = "${local.price_checker_name}-scheduler-policy"
  role   = aws_iam_role.price_checker_scheduler.id
  policy = data.aws_iam_policy_document.price_checker_scheduler.json
}

resource "aws_scheduler_schedule" "price_checker_daily" {
  name                         = "${local.price_checker_name}-daily"
  schedule_expression          = "cron(0 9 * * ? *)"
  schedule_expression_timezone = "Europe/Warsaw"

  flexible_time_window {
    mode = "OFF"
  }

  target {
    arn      = aws_lambda_alias.price_checker_live.arn
    role_arn = aws_iam_role.price_checker_scheduler.arn
    input    = jsonencode({ source = "scheduler" })

    retry_policy {
      maximum_retry_attempts = 2
    }
  }
}
