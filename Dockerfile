# syntax=docker/dockerfile:1

FROM amazoncorretto:21 AS build
WORKDIR /src
COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
COPY class01base/pom.xml class01base/
COPY class01OrderFlow/pom.xml class01OrderFlow/
COPY class02base/pom.xml class02base/
COPY class02OrderFlow/pom.xml class02OrderFlow/
COPY class03base/pom.xml class03base/
COPY class03OrderFlow/pom.xml class03OrderFlow/
COPY class04base/pom.xml class04base/
COPY class04OrderFlow/pom.xml class04OrderFlow/
COPY class06base/pom.xml class06base/
COPY class06OrderFlow/pom.xml class06OrderFlow/
COPY class07base/pom.xml class07base/
COPY class07OrderFlow/pom.xml class07OrderFlow/
COPY hw01OrderFlow/pom.xml hw01OrderFlow/
COPY hw01bank/pom.xml hw01bank/
COPY hw02OrderFlow/pom.xml hw02OrderFlow/
COPY hw02web/pom.xml hw02web/
COPY hw02legacy/pom.xml hw02legacy/
COPY hw02di/pom.xml hw02di/
RUN --mount=type=cache,target=/root/.m2 ./mvnw -B -q dependency:go-offline
COPY . .
ARG MODULE=class01base
# зависимости модуля (например, Spring в hw02OrderFlow) кладутся рядом с jar, в lib/
RUN --mount=type=cache,target=/root/.m2 ./mvnw -B -q -pl ${MODULE} -am package -DskipTests \
    && cp ${MODULE}/target/${MODULE}-*.jar /app.jar \
    && mkdir -p /lib \
    && ./mvnw -B -q -pl ${MODULE} dependency:copy-dependencies -DincludeScope=runtime -DoutputDirectory=/lib

FROM amazoncorretto:21-alpine
WORKDIR /app
COPY --from=build /app.jar app.jar
COPY --from=build /lib lib
ARG MAIN_CLASS=ru.csu.iit.master2026.oot.class01base.Main
ENV MAIN_CLASS=${MAIN_CLASS}
ENTRYPOINT ["sh", "-c", "exec java -cp \"app.jar:lib/*\" \"$MAIN_CLASS\" \"$@\"", "--"]
