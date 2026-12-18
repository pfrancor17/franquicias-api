resource "mongodbatlas_project" "this" {
  name   = var.project_name
  org_id = var.atlas_org_id
}

resource "mongodbatlas_advanced_cluster" "this" {
  project_id   = mongodbatlas_project.this.id
  name         = var.cluster_name
  cluster_type = "REPLICASET"

  replication_specs = [{
    region_configs = [{
      provider_name         = var.instance_size == "M0" ? "TENANT" : var.cloud_provider
      backing_provider_name = var.instance_size == "M0" ? var.cloud_provider : null
      region_name           = var.region
      priority              = 7
      electable_specs = {
        instance_size = var.instance_size
        node_count    = var.instance_size == "M0" ? null : 3
      }
    }]
  }]
}

resource "random_password" "db" {
  length  = 24
  special = false
}

resource "mongodbatlas_database_user" "api" {
  project_id         = mongodbatlas_project.this.id
  auth_database_name = "admin"
  username           = var.database_username
  password           = random_password.db.result

  roles {
    role_name     = "readWrite"
    database_name = var.database_name
  }

  scopes {
    name = mongodbatlas_advanced_cluster.this.name
    type = "CLUSTER"
  }
}

resource "mongodbatlas_project_ip_access_list" "allowed" {
  for_each   = toset(var.allowed_cidr_blocks)
  project_id = mongodbatlas_project.this.id
  cidr_block = each.value
  comment    = "Acceso API franquicias"
}
