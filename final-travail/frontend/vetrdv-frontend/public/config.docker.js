// Configuration lue au demarrage par le frontend (version Docker : RabbitMQ sur le port 15673).
window.VETRDV_CONFIG = {
  gatewayUrl: 'http://localhost:8090',
  keycloakUrl: 'http://localhost:8180',
  keycloakRealm: 'vetrdv',
  keycloakClientId: 'gateway',
  keycloakClientSecret: 'vetrdv-gateway-secret',
  links: {
    eureka: 'http://localhost:8761',
    swagger: 'http://localhost:8090/swagger-ui.html',
    rabbitmq: 'http://localhost:15673',
    keycloak: 'http://localhost:8180/admin/master/console/#/vetrdv'
  }
};
