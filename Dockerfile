FROM eclipse-temurin:21-jdk-noble@sha256:a14f6874e06bff96fbb3eba067a30fdb3581cf6ec59e1666b0e32b8635242138 AS build
WORKDIR /work
COPY .mvn .mvn
COPY pom.xml mvnw ./
RUN sed -i 's/\r$//' mvnw && chmod +x mvnw && ./mvnw -B -ntp -v
COPY src/main src/main
ARG REPORT_FONT="Liberation Sans"
# Only the build copy is adapted. Jasper also uses the default for unstyled fields.
RUN case "$REPORT_FONT" in "Liberation Sans"|Arial) ;; *) exit 1 ;; esac && \
    echo "net.sf.jasperreports.default.font.name=$REPORT_FONT" > src/main/resources/jasperreports.properties && \
    sed -i -E "s/fontName=\"(Arial|SansSerif)\"/fontName=\"$REPORT_FONT\"/g" src/main/resources/reports/*.jrxml && \
    ./mvnw -B -ntp -Dmaven.test.skip=true -Dproject.build.outputTimestamp=2026-12-16T00:00:00Z package

FROM eclipse-temurin:21-jre-noble@sha256:db4cf61361c5cea7f09b6bbfecfc909f5be488e00f8fb03a17c4426df1e05a25 AS runtime
RUN apt-get update && apt-get install -y --no-install-recommends fontconfig fonts-liberation2 curl wget perl-base && \
    rm -rf /var/lib/apt/lists/* && fc-cache -f && useradd -u 10001 -M -s /usr/sbin/nologin juzgado
WORKDIR /app
ENV SERVER_PORT=8080 SERVER_SHUTDOWN=graceful SPRING_LIFECYCLE_TIMEOUT_PER_SHUTDOWN_PHASE=25s \
    JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=55 -XX:InitialRAMPercentage=12 -XX:ActiveProcessorCount=2 -Djava.awt.headless=true -Duser.home=/tmp -XX:+ExitOnOutOfMemoryError"
USER 10001:10001
EXPOSE 8080
HEALTHCHECK --interval=15s --timeout=5s --start-period=75s --retries=4 \
  CMD curl --fail --silent --max-time 4 http://127.0.0.1:8080/api/test/all | grep -qx 'Public Content.'
ENTRYPOINT ["java","-jar","/app/app.jar"]

FROM build AS tests
COPY --from=runtime /usr/share/fonts/truetype/liberation/ /usr/share/fonts/truetype/liberation/
COPY src/test src/test
RUN ./mvnw -B -ntp -Dtest=JasperTemplatesTest verify
CMD ["./mvnw","-o","-B","-ntp","verify"]

FROM build AS lab-build
COPY deploy/lab/LocalOnly.java src/main/java/com/bezkoder/spring/data/jpa/pagingsorting/
RUN ./mvnw -o -B -ntp -Dmaven.test.skip=true package

FROM runtime AS lab
COPY --from=lab-build /work/target/*.jar /app/app.jar

FROM runtime AS production
COPY --from=build /work/target/*.jar /app/app.jar
