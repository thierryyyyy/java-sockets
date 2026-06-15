# Conception Architecturale de l'Application Java

## 1. Vue d'ensemble de l'Architecture
L'application sera une application lourde (desktop) en Java, basée sur une architecture client-serveur. La communication entre le client et le serveur s'effectuera via des sockets. Le serveur interagira avec une base de données distante (MySQL ou PostgreSQL) pour la gestion des données clients. Le client disposera d'une interface utilisateur graphique (GUI) affichant les données dans un `JTABLE` et gérera deux modes de fonctionnement : connecté et déconnecté.

## 2. Composants Principaux

### 2.1. Client
*   **Interface Utilisateur (GUI) :** Développée avec Swing, incluant un `JTABLE` pour afficher les données des clients.
*   **Gestion des Modes :** Logique pour basculer entre le mode connecté et le mode déconnecté.
*   **Communication Socket :** Module pour envoyer des requêtes au serveur et recevoir des réponses.
*   **Gestion du Mode Déconnecté :**
    *   Stockage temporaire des données et des opérations en attente dans des fichiers XML locaux.
    *   Mécanisme d'envoi différé des fichiers XML au serveur lorsque la connexion réseau est rétablie.
    *   Suppression des fichiers XML après un envoi réussi.
*   **Surveillance Réseau :** Un thread dédié (témoin réseau) pour vérifier l'état de la connexion réseau et informer l'application.

### 2.2. Serveur
*   **Écoute des Connexions :** Un thread principal pour écouter les connexions entrantes des clients via des sockets.
*   **Gestion des Clients :** Un thread par client connecté pour gérer les requêtes simultanées.
*   **Communication Socket :** Module pour recevoir les requêtes du client et envoyer les réponses.
*   **Accès Base de Données (DAO) :** Couche d'accès aux données pour interagir avec la base de données (MySQL ou PostgreSQL).
    *   Opérations CRUD (Create, Read, Update, Delete) sur la table `CLIENT`.
*   **Logique Métier :** Traitement des requêtes clients, validation des données, exécution des opérations sur la base de données.
*   **Notifications :** Envoi de messages de succès ou d'échec au client après chaque opération de mise à jour.

## 3. Communication Client-Serveur (Sockets)
*   **Protocole :** Un protocole de communication simple sera défini pour échanger des messages entre le client et le serveur. Les messages pourraient être sérialisés (par exemple, en JSON ou XML) pour faciliter l'échange d'objets complexes.
*   **Requêtes Client :** Le client enverra des requêtes au serveur pour ajouter, modifier, supprimer ou récupérer des enregistrements clients.
*   **Réponses Serveur :** Le serveur répondra avec le résultat de l'opération (succès/échec) et des messages de notification.

## 4. Base de Données
*   **Schéma :** Une table `CLIENT` avec les colonnes `n°client` (clé primaire), `nom`, `adresse`, `solde`.
*   **Connectivité :** Utilisation de JDBC pour se connecter à la base de données choisie (MySQL ou PostgreSQL).

## 5. Gestion des Erreurs et Notifications
*   **Côté Serveur :** Le serveur enverra des messages spécifiques (`« Enregistrement ajouté »`, `« Enregistrement modifié »`, `« Enregistrement supprimé »`, `« Opération échouée »`) au client en fonction du résultat des opérations.
*   **Côté Client :** Le client affichera ces notifications à l'utilisateur.

## 6. Surveillance Réseau (Témoin Réseau)
*   Un `Thread` dédié côté client vérifiera périodiquement la disponibilité du réseau.
*   En cas de déconnexion, l'application basculera en mode déconnecté et mettra en file d'attente les opérations.
*   En cas de reconnexion, l'application tentera d'envoyer les opérations en attente et basculera en mode connecté.
