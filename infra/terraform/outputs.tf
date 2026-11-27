output "fare_checker_function" {
  description = "Nazwa Lambdy Fare Checker (do recznego wywolania)."
  value       = aws_lambda_function.fare_checker.function_name
}

output "fare_checker_log_group" {
  description = "Grupa logow w CloudWatch."
  value       = aws_cloudwatch_log_group.fare_checker.name
}
