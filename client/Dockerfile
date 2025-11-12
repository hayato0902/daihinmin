# nginxの軽量イメージを使用
FROM nginx:alpine

# カスタムnginx設定をコピー
COPY nginx.conf /etc/nginx/conf.d/default.conf

# HTMLファイルをコピー
COPY index.html /usr/share/nginx/html/
COPY rule-creator.html /usr/share/nginx/html/

# ポート80を公開
EXPOSE 80

# nginxをフォアグラウンドで実行
CMD ["nginx", "-g", "daemon off;"]
