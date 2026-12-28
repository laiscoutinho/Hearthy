FROM node:22-alpine AS build
WORKDIR /app
COPY package.json package-lock.json ./
RUN npm ci --no-audit --no-fund
COPY . .
# Valores [FRONT] do .env da raiz chegam pelo docker-compose (build args). O script npm run config os lê.
ARG FRONT_API_LOCAL_PORT
ARG FRONT_API_PROD_URL
ARG FRONT_LINK_COUTINHOLABS
ARG FRONT_LINK_FEEDBACK
ENV FRONT_API_LOCAL_PORT=$FRONT_API_LOCAL_PORT \
    FRONT_API_PROD_URL=$FRONT_API_PROD_URL \
    FRONT_LINK_COUTINHOLABS=$FRONT_LINK_COUTINHOLABS \
    FRONT_LINK_FEEDBACK=$FRONT_LINK_FEEDBACK
RUN npm run build

FROM nginx:alpine
COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=build /app/dist/frontend/browser /usr/share/nginx/html
EXPOSE 80
