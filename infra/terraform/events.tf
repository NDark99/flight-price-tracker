# Etap 4: wlasna szyna zdarzen projektu. Serwisy publikuja na nia zdarzenia (PriceDropped, pozniej TripAdded),
# a reguly decyduja, kto je dostaje. Producent nie wie nic o odbiorcach: to luzne powiazanie mikroserwisow.
resource "aws_cloudwatch_event_bus" "main" {
  name = "flight-price-tracker"
}

# --- Podglad: kazde zdarzenie z szyny laduje tez w CloudWatch Logs (debugowanie, zanim powstanie Notifier) ---
resource "aws_cloudwatch_log_group" "events" {
  name              = "/aws/events/flight-price-tracker" # EventBridge wymaga prefiksu /aws/events/
  retention_in_days = 7
}

data "aws_iam_policy_document" "events_to_logs" {
  statement {
    actions   = ["logs:CreateLogStream", "logs:PutLogEvents"]
    resources = ["${aws_cloudwatch_log_group.events.arn}:*"]
    principals {
      type        = "Service"
      identifiers = ["events.amazonaws.com", "delivery.logs.amazonaws.com"]
    }
  }
}

resource "aws_cloudwatch_log_resource_policy" "events_to_logs" {
  policy_name     = "flight-price-tracker-events-to-logs"
  policy_document = data.aws_iam_policy_document.events_to_logs.json
}

resource "aws_cloudwatch_event_rule" "all_to_logs" {
  name           = "all-events-to-logs"
  event_bus_name = aws_cloudwatch_event_bus.main.name
  event_pattern  = jsonencode({ source = [{ prefix = "pl.flighttracker" }] })
}

resource "aws_cloudwatch_event_target" "all_to_logs" {
  rule           = aws_cloudwatch_event_rule.all_to_logs.name
  event_bus_name = aws_cloudwatch_event_bus.main.name
  arn            = aws_cloudwatch_log_group.events.arn
  depends_on     = [aws_cloudwatch_log_resource_policy.events_to_logs]
}
