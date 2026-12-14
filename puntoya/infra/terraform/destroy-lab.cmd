@echo off
setlocal
set AWS_REGION=us-east-1
echo == Checking AWS credentials ==
aws sts get-caller-identity || exit /b 1
echo.
echo == Terraform DESTROY (removes billable resources) ==
terraform destroy -var-file=lab.tfvars
echo.
echo Verify in AWS console: no EC2 running, no RDS, no ALB, no NAT, no orphan EBS/EIPs.
endlocal
