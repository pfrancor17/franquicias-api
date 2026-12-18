#!/usr/bin/env bash
# Despliega todo en AWS: crea la infraestructura, sube la imagen a ECR y actualiza ECS.
# Requiere: aws cli configurado, docker, terraform y las llaves de Atlas exportadas.
set -euo pipefail

cd "$(dirname "$0")/../terraform"

TAG=$(git rev-parse --short HEAD)
REGION=$(terraform output -raw aws_region 2>/dev/null || echo "${AWS_REGION:-us-east-1}")

terraform init -input=false

# 1. Primero el repositorio de ECR, para tener dónde subir la imagen
terraform apply -input=false -auto-approve -target=aws_ecr_repository.api
REPO=$(terraform output -raw ecr_repository_url)

# 2. Construir y subir la imagen (ARM64, igual que la task de Fargate)
aws ecr get-login-password --region "$REGION" | docker login --username AWS --password-stdin "${REPO%%/*}"
docker build --platform linux/arm64 -t "$REPO:$TAG" ..
docker push "$REPO:$TAG"

# 3. El resto: Atlas, red, balanceador y servicio ECS con la imagen nueva
terraform apply -input=false -var "image_tag=$TAG"

echo
echo "API desplegada en: $(terraform output -raw api_url)"
echo "(la primera vez tarda 2-3 minutos en responder mientras arranca la tarea)"
