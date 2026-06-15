# Utiliser une image JDK légère
FROM openjdk:11-jre-slim

# Créer le répertoire de travail
WORKDIR /app

# Copier les fichiers compilés et les bibliothèques
COPY bin/ /app/bin/
COPY lib/ /app/lib/
COPY server_config.properties /app/

# Exposer le port du serveur (Socket)
EXPOSE 12345

# Lancer le serveur
# Note : On inclut le driver JDBC dans le classpath
CMD ["java", "-cp", "bin:lib/*", "server.JavaServer"]
