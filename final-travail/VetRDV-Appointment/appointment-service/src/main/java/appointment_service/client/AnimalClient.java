package appointment_service.client;
import appointment_service.exception.ServiceUnavailableException;
import feign.FeignException;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
@FeignClient(name="animals",path="/animals",fallbackFactory=appointment_service.client.fallback.AnimalClientFallbackFactory.class)
public interface AnimalClient {
 @GetMapping("/{id}") AnimalDto findAnimal(@PathVariable Long id,@RequestHeader("X-User-Id") Long userId,@RequestHeader("X-User-Role") String role);
 default AnimalDto findAnimalChecked(Long id,Long userId){try{return findAnimal(id,userId,"OWNER");}catch(FeignException.NotFound e){return null;}catch(feign.codec.DecodeException e){throw new appointment_service.exception.BadGatewayException("Réponse illisible d'Animal Service pour l'animal "+id);}catch(FeignException e){if(e.status()==403)throw new appointment_service.exception.ForbiddenException("Accès interdit à cet animal");throw new ServiceUnavailableException("Animal Service indisponible : impossible de vérifier l'animal "+id);}}
}
