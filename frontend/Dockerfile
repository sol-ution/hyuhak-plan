# Railway 정적 서비스용. frontend/ 를 nginx 로 서빙한다.
# Root Directory 를 frontend 로 지정하면 Railway 가 이 파일로 빌드한다.
FROM nginx:alpine

# Railway 가 PORT 를 주입한다. 로컬 테스트용 기본값만 둔다.
ENV PORT=8080

# envsubst 가 $uri 같은 nginx 변수까지 먹지 않도록 PORT 만 치환하게 제한
ENV NGINX_ENVSUBST_FILTER=PORT

COPY nginx.conf.template /etc/nginx/templates/default.conf.template
COPY . /usr/share/nginx/html

# 소스 파일이 그대로 서빙되지 않게 정리
RUN rm -f /usr/share/nginx/html/Dockerfile \
          /usr/share/nginx/html/nginx.conf.template \
          /usr/share/nginx/html/README.md
