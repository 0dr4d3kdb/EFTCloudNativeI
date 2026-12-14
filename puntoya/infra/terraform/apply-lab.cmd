@echo off
setlocal
set AWS_REGION=us-east-1
echo == Checking AWS credentials ==
aws sts get-caller-identity || exit /b 1
echo.
echo == Terraform apply (LAB COST MODE) ==
terraform init || exit /b 1
terraform apply -var-file=lab.tfvars
echo.
echo == Outputs (use instance IDs for SSM) ==
terraform output
endlocal
