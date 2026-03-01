# 基础镜像
FROM openjdk:17-jdk-slim

# 作者信息
LABEL maintainer="ReMall Team"

# 设置工作目录
WORKDIR /app

# 暴露端口
EXPOSE 8080

# 将构建好的 JAR 包复制到镜像中
# 注意：这需要先在宿主机执行 mvn package
COPY target/*.jar app.jar

# 创建上传目录（确保目录存在）
RUN mkdir -p uploads

# 设置时区
ENV TZ=Asia/Shanghai
RUN ln -snf /usr/share/zoneinfo/$TZ /etc/localtime && echo $TZ > /etc/timezone

# 启动命令
# 支持通过环境变量覆盖配置，例如：docker run -e DB_HOST=192.168.1.10 ...
ENTRYPOINT ["java", "-Djava.security.egd=file:/dev/./urandom", "-jar", "app.jar"]
