output "cluster_srv_address" {
  description = "Dirección SRV del clúster"
  value       = mongodbatlas_advanced_cluster.this.connection_strings.standard_srv
}

output "mongodb_uri" {
  description = "URI completa para la variable MONGODB_URI de la API"
  sensitive   = true
  value = "${replace(
    mongodbatlas_advanced_cluster.this.connection_strings.standard_srv,
    "mongodb+srv://",
    "mongodb+srv://${mongodbatlas_database_user.api.username}:${random_password.db.result}@"
  )}/${var.database_name}?retryWrites=true&w=majority"
}
