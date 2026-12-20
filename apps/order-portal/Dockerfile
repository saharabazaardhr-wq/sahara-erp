# Build the order portal as a static export, then serve it with nginx.
FROM node:20-alpine AS build
WORKDIR /app
COPY package*.json ./
RUN npm ci || npm install
COPY . .
ARG NEXT_PUBLIC_ERP_API_URL
ENV STATIC_EXPORT=1
ENV NEXT_PUBLIC_ERP_API_URL=$NEXT_PUBLIC_ERP_API_URL
RUN npx next build

FROM nginx:alpine
COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=build /app/out /usr/share/nginx/html
EXPOSE 80
