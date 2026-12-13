#!/usr/bin/env bash
# Open port 22 of the instance's security group to GitHub Actions' IP ranges only.
# Run on the INSTANCE itself (browser terminal), because the instance's IAM role makes
# the AWS CLI work there with no keys.
#
#   bash github-sg-rule.sh            # show what it would change
#   bash github-sg-rule.sh --apply    # create the rule
set -euo pipefail
APPLY=false; [ "${1:-}" = "--apply" ] && APPLY=true

command -v aws >/dev/null || { echo "install the AWS CLI: sudo snap install aws-cli --classic"; exit 1; }

REGION=$(curl -fsS http://169.254.169.254/latest/meta-data/placement/region)
SG=$(curl -fsS http://169.254.169.254/latest/meta-data/security-groups | head -1)
SG_ID=$(aws ec2 describe-security-groups --region "$REGION" \
  --filters "Name=group-name,Values=$SG" --query 'SecurityGroups[0].GroupId' --output text)

echo "region=$REGION security-group=$SG ($SG_ID)"
echo "current rules allowing 22 from anywhere:"
aws ec2 describe-security-groups --region "$REGION" --group-ids "$SG_ID" \
  --query "SecurityGroups[0].IpPermissions[?FromPort==\`22\`]" --output table

# GitHub publishes its ranges; only the "actions" set needs SSH.
RANGES=$(curl -fsS https://api.github.com/meta | grep -o '"actions":\[[^]]*\]' | tr -d '"[]' | sed 's/actions://' | tr ',' '\n' | grep -E '^[0-9]' )
echo "GitHub Actions CIDRs: $(echo "$RANGES" | wc -l)"

if [ "$APPLY" != true ]; then
  echo "dry run: re-run with --apply to allow 22 from those ranges (IPv4 only)"
  exit 0
fi

# One rule per range: AWS has no "many CIDRs" form for a single call.
for cidr in $RANGES; do
  case "$cidr" in *:*) continue;; esac   # IPv4 only, the instance has no IPv6
  aws ec2 authorize-security-group-ingress --region "$REGION" --group-id "$SG_ID" \
    --ip-permissions "IpProtocol=tcp,FromPort=22,ToPort=22,IpRanges=[{CidrIp=$cidr,Description=github-actions}]" \
    --output text >/dev/null 2>&1 && echo "  allowed $cidr" || echo "  skipped $cidr (already present or invalid)"
done
echo "done. Rules are live; GitHub's runners can now reach SSH."
