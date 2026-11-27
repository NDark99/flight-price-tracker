output "price_checker_function" {
  description = "Nazwa Lambdy Price Checker (do recznego wywolania)."
  value       = aws_lambda_function.price_checker.function_name
}

output "price_checker_log_group" {
  description = "Grupa logow w CloudWatch."
  value       = aws_cloudwatch_log_group.price_checker.name
}
