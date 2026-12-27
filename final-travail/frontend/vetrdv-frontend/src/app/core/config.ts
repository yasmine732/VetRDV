export interface VetRdvConfig {
  gatewayUrl: string;
  keycloakUrl: string;
  keycloakRealm: string;
  keycloakClientId: string;
  keycloakClientSecret: string;
  links: { eureka: string; swagger: string; rabbitmq: string; keycloak: string };
}

const defaults: VetRdvConfig = {
  gatewayUrl: 'http://localhost:8090',
  keycloakUrl: 'http://localhost:8180',
  keycloakRealm: 'vetrdv',
  keycloakClientId: 'gateway',
  keycloakClientSecret: 'vetrdv-gateway-secret',
  links: {
    eureka: 'http://localhost:8761',
    swagger: 'http://localhost:8090/swagger-ui.html',
    rabbitmq: 'http://localhost:15672',
    keycloak: 'http://localhost:8180/admin/master/console/#/vetrdv',
  },
};

/** Configuration chargee par public/config.js (window.VETRDV_CONFIG). */
export const CONFIG: VetRdvConfig = {
  ...defaults,
  ...((globalThis as any).VETRDV_CONFIG ?? {}),
  links: { ...defaults.links, ...((globalThis as any).VETRDV_CONFIG?.links ?? {}) },
};
