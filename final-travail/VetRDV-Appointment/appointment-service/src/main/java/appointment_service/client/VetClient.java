package appointment_service.client;
import appointment_service.exception.ServiceUnavailableException;
import feign.FeignException;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import java.util.List;
@FeignClient(name="vetservice",fallbackFactory=appointment_service.client.fallback.VetClientFallbackFactory.class)
public interface VetClient {
 @GetMapping("/slots/vet/{vetId}") List<SlotDto> findSlots(@PathVariable Long vetId);
 @GetMapping("/vets/{vetId}") VetDto findVet(@PathVariable Long vetId);
 default List<SlotDto> findSlotsOfVet(Long vetId){try{if(findVet(vetId)==null)return null;return findSlots(vetId);}catch(FeignException.NotFound e){return null;}catch(feign.codec.DecodeException e){throw new appointment_service.exception.BadGatewayException("Réponse illisible de Vet Service (créneaux du vétérinaire "+vetId+")");}catch(FeignException e){throw new ServiceUnavailableException("Vet Service indisponible : impossible de vérifier le créneau");}}
 record VetDto(Long id,Long userId,String nom,String specialite){}
}
