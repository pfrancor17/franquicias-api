output "api_url" {
  description = "URL pública de la API"
  value       = "http://${aws_lb.api.dns_name}"
}

output "ecr_repository_url" {
  value = aws_ecr_repository.api.repository_url
}

output "ecs_cluster" {
  value = aws_ecs_cluster.main.name
}

output "ecs_service" {
  value = aws_ecs_service.api.name
}

output "mongodb_uri" {
  description = "Para correr la API local contra Atlas: export MONGODB_URI=$(terraform output -raw mongodb_uri)"
  value       = local.mongodb_uri
  sensitive   = true
}

output "aws_region" {
  value = var.aws_region
}
