const issuer='http://localhost:8180/realms/vetrdv/protocol/openid-connect/';
const client_id='vetrdv-angular', redirect_uri=location.origin+'/';
function base64url(bytes:Uint8Array){
  return btoa(String.fromCharCode(...bytes)).replaceAll('+','-').replaceAll('/','_').replace(/=+$/,'');
}
export async function authorize(){
  const verifier=base64url(crypto.getRandomValues(new Uint8Array(48)));
  const state=crypto.randomUUID();
  sessionStorage.setItem('pkce',JSON.stringify({verifier,state}));
  const digest=await crypto.subtle.digest('SHA-256',new TextEncoder().encode(verifier));
  location.assign(issuer+'auth?'+new URLSearchParams({client_id,redirect_uri,state,scope:'openid email profile',response_type:'code',code_challenge_method:'S256',code_challenge:base64url(new Uint8Array(digest))}));
}
export async function callback(){
  const params=new URLSearchParams(location.search);
  const code=params.get('code');
  if(!code && !params.has('error'))return null;
  history.replaceState({},'', '/');
  const pkce=JSON.parse(sessionStorage.getItem('pkce')||'{}');
  sessionStorage.removeItem('pkce');
  if(!code || !pkce.state || params.get('state')!==pkce.state)throw Error('Connexion interrompue. Réessayez.');
  const result=await fetch(issuer+'token',{method:'POST',body:new URLSearchParams({client_id,redirect_uri,code,grant_type:'authorization_code',code_verifier:pkce.verifier})});
  if(!result.ok)throw Error('Connexion Keycloak refusée.');
  const {access_token,id_token}=await result.json();
  const encoded=access_token.split('.')[1].replaceAll('-','+').replaceAll('_','/');
  const claims=JSON.parse(atob(encoded));
  if(!Number.isSafeInteger(claims.userId))throw Error('Compte non lié à VetRDV.');
  return {token:access_token,id:claims.userId,idToken:id_token};
}
export function endSession(idToken:string){
  location.assign(issuer+'logout?'+new URLSearchParams({id_token_hint:idToken,client_id,post_logout_redirect_uri:redirect_uri}));
}
