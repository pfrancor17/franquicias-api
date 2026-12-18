variable "project_name" {
  type    = string
  default = "franquicias"
}

# ---------- AWS ----------

variable "aws_region" {
  type    = string
  default = "us-east-1"
}

variable "image_tag" {
  description = "Tag de la imagen en ECR que va a correr ECS"
  type        = string
  default     = "latest"
}

variable "task_cpu" {
  type    = number
  default = 256
}

variable "task_memory" {
  type    = number
  default = 512
}

variable "desired_count" {
  type    = number
  default = 1
}

# ---------- MongoDB Atlas ----------

variable "atlas_org_id" {
  description = "ID de la organización en MongoDB Atlas"
  type        = string
}

variable "atlas_cluster_name" {
  type    = string
  default = "franquicias-cluster"
}

variable "atlas_instance_size" {
  description = "M0 es la capa gratis"
  type        = string
  default     = "M0"
}

variable "atlas_region" {
  description = "Región de Atlas, debe coincidir con la de AWS (us-east-1 = US_EAST_1)"
  type        = string
  default     = "US_EAST_1"
}

variable "database_name" {
  type    = string
  default = "franquicias"
}

variable "database_username" {
  type    = string
  default = "franquicias-api"
}

variable "allowed_cidr_blocks" {
  description = <<-EOT
    IPs que pueden entrar al clúster. Las tareas de Fargate no tienen IP fija,
    por eso por defecto se abre a 0.0.0.0/0 (el acceso igual exige usuario y clave).
  EOT
  type        = list(string)
  default     = ["0.0.0.0/0"]
}
