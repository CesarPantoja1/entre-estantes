FROM node:24.20.0-bookworm-slim
WORKDIR /app
COPY package.json package-lock.json ./
RUN npm ci
COPY angular.json tsconfig*.json ./
COPY src src
COPY public public
EXPOSE 4200
CMD ["npm", "start", "--", "--host", "0.0.0.0"]
