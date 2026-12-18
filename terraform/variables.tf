variable "atlas_org_id" {
  description = "ID de la organización de MongoDB Atlas"
  type        = string
}

variable "project_name" {
  description = "Nombre del proyecto en Atlas"
  type        = string
  default     = "franquicias"
}

variable "cluster_name" {
  description = "Nombre del clúster"
  type        = string
  default     = "franquicias-cluster"
}

variable "instance_size" {
  description = "Tamaño del clúster (M0 = capa gratuita)"
  type        = string
  default     = "M0"
}

variable "cloud_provider" {
  description = "Proveedor de nube subyacente (AWS, GCP o AZURE)"
  type        = string
  default     = "AWS"
}

variable "region" {
  description = "Región en formato Atlas, p. ej. US_EAST_1"
  type        = string
  default     = "US_EAST_1"
}

variable "database_name" {
  description = "Base de datos que usará la API"
  type        = string
  default     = "franquicias"
}

variable "database_username" {
  description = "Usuario de base de datos para la API"
  type        = string
  default     = "franquicias-api"
}

variable "allowed_cidr_blocks" {
  description = "CIDRs con acceso al clúster. Usa tu IP pública (x.x.x.x/32); 0.0.0.0/0 solo para pruebas."
  type        = list(string)
}
