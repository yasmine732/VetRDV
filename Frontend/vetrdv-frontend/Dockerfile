# syntax=docker/dockerfile:1
# Etape 1 : compiler l'application Angular
FROM node:22-alpine AS build
WORKDIR /app
COPY package.json package-lock.json ./
RUN npm ci
COPY . .
RUN npx ng build --configuration production

# Etape 2 : servir les fichiers statiques avec nginx
FROM nginx:alpine
COPY --from=build /app/dist/vetrdv-frontend/browser /usr/share/nginx/html
# Version Docker de la configuration (RabbitMQ sur 15673)
COPY public/config.docker.js /usr/share/nginx/html/config.js
EXPOSE 80
