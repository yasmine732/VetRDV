// Configuration lue au demarrage par le frontend (modifiable sans recompiler).
window.VETRDV_CONFIG = {
  gatewayUrl: 'http://localhost:8090',
  keycloakUrl: 'http://localhost:8180',
  keycloakRealm: 'vetrdv',
  keycloakClientId: 'gateway',
  keycloakClientSecret: 'vetrdv-gateway-secret',
  links: {
    eureka: 'http://localhost:8761',
    swagger: 'http://localhost:8090/swagger-ui.html',
    rabbitmq: 'http://localhost:15672',
    keycloak: 'http://localhost:8180/admin/master/console/#/vetrdv'
  }
};
