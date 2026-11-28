# Etap 3-4: Price Checker jako Lambda uruchamiana wedlug harmonogramu (var.schedule_expression).
# Przed `terraform apply` zbuduj paczke: `mvn -pl price-checker -am package` (w katalogu glownym repo).
# Klucz SerpApi zapisz raz w SSM (patrz README); Terraform zna tylko nazwe parametru, nie sam klucz.

locals {
  price_checker_name = "price-checker"
  price_checker_jar  = "${path.module}/../../price-checker/target/price-checker-0.1.0-SNAPSHOT.jar"
}

# --- Logi: wlasna grupa z krotka retencja, zeby logi nie rosly w nieskonczonosc ---
resource "aws_cloudwatch_log_group" "price_checker" {
  name              = "/aws/lambda/${local.price_checker_name}"
  retention_in_days = 7
}

# --- Etap 4: historia cen, wlasna baza Price Checkera (baza per serwis) ---
# Klucz partycji pk = "WAW-ALC#2027-06-16", klucz sortowania checkedAt: kazde sprawdzenie to nowy wiersz.
resource "aws_dynamodb_table" "price_history" {
  name         = "price-history"
  billing_mode = "PAY_PER_REQUEST" # placimy za zapytania, przy kilkudziesieciu dziennie to ~0 USD
  hash_key     = "pk"
  range_key    = "checkedAt"

  attribute {
    name = "pk"
    type = "S"
  }

  attribute {
    name = "checkedAt"
    type = "S"
  }
}

# --- Rola IAM Lambdy: tylko to, czego potrzebuje (najmniejsze uprawnienia) ---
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

  statement {
    sid       = "ReadSerpApiKey"
    actions   = ["ssm:GetParameter"]
    resources = ["arn:aws:ssm:${var.aws_region}:${data.aws_caller_identity.current.account_id}:parameter${var.serpapi_key_parameter}"]
  }

  statement {
    sid       = "PriceHistory"
    actions   = ["dynamodb:PutItem", "dynamodb:Query"]
    resources = [aws_dynamodb_table.price_history.arn]
  }

  statement {
    sid       = "PublishEvents"
    actions   = ["events:PutEvents"]
    resources = [aws_cloudwatch_event_bus.main.arn]
  }
}

data "aws_caller_identity" "current" {}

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
  handler          = "pl.flighttracker.prices.CheckPricesHandler::handleRequest"
  filename         = local.price_checker_jar
  source_code_hash = filebase64sha256(local.price_checker_jar)
  memory_size      = 512
  timeout          = 300
  publish          = true # SnapStart dziala tylko na opublikowanych wersjach

  snap_start {
    apply_on = "PublishedVersions"
  }

  environment {
    variables = {
      ROUTES               = join(";", [for r in var.routes : "${r.origin}-${r.destination}:${r.from}:${r.to}"])
      ADULTS               = tostring(var.adults)
      CURRENCY             = "PLN"
      MAX_SEARCHES_PER_RUN = tostring(var.max_searches_per_run)
      SERPAPI_KEY_PARAM    = var.serpapi_key_parameter
      PRICE_TABLE          = aws_dynamodb_table.price_history.name
      EVENT_BUS            = aws_cloudwatch_event_bus.main.name
      STAY_MIN_DAYS        = tostring(var.stay_days.min)
      STAY_MAX_DAYS        = tostring(var.stay_days.max)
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

# --- Harmonogram: domyslnie pon. i czw. o 9:00 czasu polskiego (18 dat, limit 20 x do 10 uruchomien = do 200/mies.) ---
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

resource "aws_scheduler_schedule" "price_checker" {
  name                         = "${local.price_checker_name}-schedule"
  schedule_expression          = var.schedule_expression
  schedule_expression_timezone = "Europe/Warsaw"

  flexible_time_window {
    mode = "OFF"
  }

  target {
    arn      = aws_lambda_alias.price_checker_live.arn
    role_arn = aws_iam_role.price_checker_scheduler.arn
    input    = jsonencode({ source = "scheduler" })

    retry_policy {
      maximum_retry_attempts = 0 # ponowienie zuzyloby kolejne wyszukiwania z limitu
    }
  }
}
