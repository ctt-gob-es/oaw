FROM tomcat:7.0-jre8

ENV JAVA_OPTS "-Dhttp.proxyHost=proxy -Dhttp.proxyPort=18088"

COPY start.sh /usr/local/start.sh 
COPY tomcat-users.xml /usr/local/tomcat/conf/tomcat-users.xml
RUN chmod 755 /usr/local/start.sh
RUN mkdir -p /app/properties

ENTRYPOINT ["/usr/local/start.sh"]
