variable "aws_region" { type = string
default = "ap-south-1" }
variable "project" { type = string
default = "bms" }
variable "environment" {
  type = string
  validation { condition = contains(["dev", "qa", "staging", "prod"], var.environment)
error_message = "environment must be dev, qa, staging, or prod." }
}
variable "vpc_cidr" { type = string
default = "10.40.0.0/16" }
variable "cluster_version" { type = string
default = "1.34" }
variable "eks_node_instance_types" { type = list(string)
default = ["m6i.large"] }
variable "eks_min_size" { type = number
default = 2 }
variable "eks_desired_size" { type = number
default = 3 }
variable "eks_max_size" { type = number
default = 8 }
variable "db_instance_class" { type = string
default = "db.t4g.medium" }
variable "db_allocated_storage" { type = number
default = 100 }
variable "db_max_allocated_storage" { type = number
default = 500 }
variable "db_name" { type = string
default = "bms_booking" }
variable "db_username" { type = string
default = "bms_admin" }
variable "msk_instance_type" { type = string
default = "kafka.m5.large" }
variable "redis_node_type" { type = string
default = "cache.t4g.small" }
variable "redis_num_cache_clusters" { type = number
default = 2 }
variable "frontend_domain_aliases" { type = list(string)
default = [] }
variable "acm_certificate_arn" { type = string
default = null }
variable "github_repository" { type = string
default = null
description = "owner/repository for GitHub Actions OIDC trust, e.g. org/bookmyshow." }
variable "tags" { type = map(string)
default = {} }

variable "cluster_endpoint_public_access_cidrs" {
  type = list(string)
  default = []
  description = "Optional CIDRs allowed to reach the public EKS API. Empty keeps the API private-only."
}

variable "api_origin_domain" {
  type = string
  default = null
  description = "DNS name for the HTTPS ALB origin, e.g. api.example.com with an ACM certificate matching that name."
}
