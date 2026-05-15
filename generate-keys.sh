#!/bin/bash
# 生成签名密钥 (只需要运行一次)
# 用法: bash generate-keys.sh
# 然后去 GitHub 仓库 Settings → Secrets and variables → Actions 添加:
#   SIGNING_KEY         - base64 编码的 haimi.keystore
#   KEY_ALIAS           - haimi
#   KEY_STORE_PASSWORD  - 你设置的密码
#   KEY_PASSWORD        - 你设置的密码

KEYSTORE_FILE="haimi.keystore"
KEY_ALIAS="haimi"
VALIDITY_DAYS=10000

echo "=== 生成 Android 签名密钥 ==="
echo ""

read -sp "请输入密钥库密码: " STORE_PASS
echo ""
read -sp "请再次输入: " STORE_PASS2
echo ""
if [ "$STORE_PASS" != "$STORE_PASS2" ]; then
    echo "密码不匹配!"
    exit 1
fi

keytool -genkey -v \
    -keystore "$KEYSTORE_FILE" \
    -alias "$KEY_ALIAS" \
    -keyalg RSA \
    -keysize 2048 \
    -validity $VALIDITY_DAYS \
    -storepass "$STORE_PASS" \
    -keypass "$STORE_PASS"

echo ""
echo "=== 生成完成! ==="
echo "密钥库文件: $KEYSTORE_FILE"
echo ""
echo "现在执行以下命令获取 base64:"
echo "  base64 -w0 $KEYSTORE_FILE | pbcopy  (Mac)"
echo "  base64 -w0 $KEYSTORE_FILE | xclip -selection clipboard  (Linux)"
echo "  certutil -encode $KEYSTORE_FILE temp.txt && type temp.txt  (Windows)"
echo ""
echo "把内容添加到 GitHub Secrets:"
echo "  SIGNING_KEY: base64 编码的密钥库"
echo "  KEY_ALIAS: $KEY_ALIAS"
echo "  KEY_STORE_PASSWORD: $STORE_PASS"
echo "  KEY_PASSWORD: $STORE_PASS"
