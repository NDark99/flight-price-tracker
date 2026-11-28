output "price_checker_function" {
  description = "Nazwa Lambdy Price Checker (do recznego wywolania)."
  value       = aws_lambda_function.price_checker.function_name
}

output "price_checker_log_group" {
  description = "Grupa logow w CloudWatch."
  value       = aws_cloudwatch_log_group.price_checker.name
}

output "price_history_table" {
  description = "Tabela DynamoDB z historia cen."
  value       = aws_dynamodb_table.price_history.name
}

output "events_log_group" {
  description = "Podglad wszystkich zdarzen z szyny EventBridge."
  value       = aws_cloudwatch_log_group.events.name
}

output "notifier_dlq" {
  description = "Kolejka wiadomosci, ktorych Notifier nie zdolal obsluzyc po 3 probach."
  value       = aws_sqs_queue.notifier_dlq.name
}
