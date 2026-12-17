package com.bezkoder.spring.data.jpa.pagingsorting.controller;

import com.bezkoder.spring.data.jpa.pagingsorting.service.AltaInfraccion;
import java.sql.SQLException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.NestedExceptionUtils;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.transaction.TransactionException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Set;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import jakarta.transaction.Transactional;

import com.bezkoder.spring.data.jpa.pagingsorting.model.Convenio;
import com.bezkoder.spring.data.jpa.pagingsorting.model.PagosCuotas;
import com.bezkoder.spring.data.jpa.pagingsorting.repository.EntregaRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.domain.Sort.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.bezkoder.spring.data.jpa.pagingsorting.model.Infraccione;

import com.bezkoder.spring.data.jpa.pagingsorting.repository.InfracionesRepository;


@RestController
@RequestMapping("/api")

public class InfracionesController {
    private static final Logger log = LoggerFactory.getLogger(InfracionesController.class);

    @Autowired
    AltaInfraccion alta;

	@Autowired
	InfracionesRepository infracionesRepository;

    @Autowired
    EntregaRepository entregaRepository;
	
	private Sort.Direction getSortDirection(String direction) {
	    if (direction.equals("asc")) {
	      return Sort.Direction.ASC;
	    } else if (direction.equals("desc")) {
	      return Sort.Direction.DESC;
	    }

	    return Sort.Direction.ASC;
	  }

    @PutMapping("/infraciones/{id}/entrega")
    public ResponseEntity<Infraccione> updateEntregaOficio(
            @PathVariable("id") Long id,
            @RequestBody com.bezkoder.spring.data.jpa.pagingsorting.payload.EntregaUpdateRequest body
    ) {
        Optional<Infraccione> infraccionOpt = infracionesRepository.findById(id);
        if (!infraccionOpt.isPresent()) {
            return new ResponseEntity<>(HttpStatus.NOT_FOUND);
        }

        Infraccione infraccion = infraccionOpt.get();

        Set<Long> ids = new HashSet<>();
        if (body.getEntregaIds() != null) {
            ids.addAll(body.getEntregaIds());
        }
        if (ids.contains(null)) {
            return ResponseEntity.badRequest().build();
        }
        List<com.bezkoder.spring.data.jpa.pagingsorting.model.Entrega> entregas =
                entregaRepository.findAllById(ids);
        if (entregas.size() != ids.size()) {
            return ResponseEntity.notFound().build();
        }
        infraccion.setObservacionesEntrega(body.getObservacionesEntrega());
        infraccion.getEntregas().clear();
        infraccion.getEntregas().addAll(entregas);

        Infraccione saved = infracionesRepository.save(infraccion);
        return new ResponseEntity<>(saved, HttpStatus.OK);
    }
	  @GetMapping("/infraciones")
	  public ResponseEntity<Map<String, Object>> getAllTutorialsPage(
	      @RequestParam(required = false) String title,
	      @RequestParam(defaultValue = "dni") String campo,
	      @RequestParam(defaultValue = "0") int page,
	      @RequestParam(defaultValue = "5") int size,
	      @RequestParam(defaultValue = "causa,desc") String[] sort) {

	    try {
	      List<Order> orders = new ArrayList<Order>();

	      if (sort[0].contains(",")) {
	        // will sort more than 2 fields
	        // sortOrder="field, direction"
	        for (String sortOrder : sort) {
	          String[] _sort = sortOrder.split(",");
	          orders.add(new Order(getSortDirection(_sort[1]), _sort[0]));
	        }
	      } else {
	        // sort=[field, direction]
	        orders.add(new Order(getSortDirection(sort[1]), sort[0]));
	      }

	      List<Infraccione> infracciones = new ArrayList<Infraccione>();
	      Pageable pagingSort = PageRequest.of(page, size, Sort.by(orders));

	      Page<Infraccione> pageTuts;
	      if (title == null)
	        pageTuts = infracionesRepository.findAll(pagingSort);
	      else
	    	  switch (campo) {
	    	  case "dni":
	    		  pageTuts = infracionesRepository.findByDniContaining(title, pagingSort);
	    		  break;
	    	  case "nombre":
	    		  pageTuts = infracionesRepository.findByNombreContaining(title, pagingSort);//findByDniContaining(title, pagingSort);
	    		  break;
	    	  case "acta":
	    		  pageTuts = infracionesRepository.findByActaContaining(title, pagingSort);//findByDniContaining(title, pagingSort);
	    		  break;
	    	  case "dominio":
	    		  pageTuts = infracionesRepository.findByDominioContaining(title, pagingSort);//findByDniContaining(title, pagingSort);
	    		  break;
	    	  case "causa":
	    		  pageTuts = infracionesRepository.findByCausaContaining(title, pagingSort);//findByDniContaining(title, pagingSort);
	    		  break;
				  case "nombreTitular":
					  pageTuts = infracionesRepository.findByNombreTitularContaining(title, pagingSort);//findByDniContaining(title, pagingSort);
					  break;
				  case "dniTitular":
					  pageTuts = infracionesRepository.findByDniTitularContaining(title, pagingSort);//findByDniContaining(title, pagingSort);
					  break;
	    	  default:
	    		  pageTuts = infracionesRepository.findByDniContaining(title, pagingSort);
	    	    break;
	    	}
	          //findByNombreContaining(title, pagingSort);//findByTitleContaining(title, pagingSort);

	      
	      infracciones  = pageTuts.getContent();

	      Map<String, Object> response = new HashMap<>();
	      response.put("infracciones", infracciones );
	      response.put("currentPage", pageTuts.getNumber());
	      response.put("totalItems", pageTuts.getTotalElements());
	      response.put("totalPages", pageTuts.getTotalPages());

	      return new ResponseEntity<>(response, HttpStatus.OK);
	    } catch (Exception e) {
	      return ResponseEntity.internalServerError().build();
	    }
	  }

	   @GetMapping("/infraciones/{id}")
	  public ResponseEntity<Infraccione> getTutorialById(@PathVariable("id") Long id) {
	    Optional<Infraccione> tutorialData = infracionesRepository.findById(id);
	    
	    if (tutorialData.isPresent()) {
	      return new ResponseEntity<>(tutorialData.get(), HttpStatus.OK);
	    } else {
	      return new ResponseEntity<>(HttpStatus.NOT_FOUND);
	    }
	  }

     @Transactional
     @PostMapping("/infraciones/{id}/convenio")
     public ResponseEntity<Infraccione> createConvenio(
             @PathVariable("id") Long id,
             @RequestBody Infraccione body
     ) {
         Optional<Infraccione> infraccionOpt = infracionesRepository.findById(id);

         if (!infraccionOpt.isPresent()) {
             return new ResponseEntity<>(HttpStatus.NOT_FOUND);
         }

         Infraccione infraccion = infraccionOpt.get();

         if (body.getId() != null && !id.equals(body.getId())) {
             return ResponseEntity.badRequest().build();
         }
         if (infraccion.getConvenio() != null) {
             return new ResponseEntity<>(HttpStatus.CONFLICT);
         }

         Convenio convenio = body.getConvenio();
         if (convenio == null || convenio.getCant_cuotas() == null || convenio.getCant_cuotas() <= 0) {
             return new ResponseEntity<>(HttpStatus.BAD_REQUEST);
         }

         if (convenio.getId() != null || (convenio.getCuotas() != null &&
                 convenio.getCuotas().stream().anyMatch(c -> c == null || c.getId() != null))) {
             return ResponseEntity.badRequest().build();
         }
         infraccion.setValor(body.getValor());

         convenio.setId(null);
         convenio.setInfracciones(infraccion);

         if (convenio.getCuotas() != null) {
             for (PagosCuotas cuota : convenio.getCuotas()) {
                 cuota.setId(null);
                 cuota.setConvenio(convenio);
             }
         }

         infraccion.setConvenio(convenio);

         return new ResponseEntity<>(infracionesRepository.save(infraccion), HttpStatus.CREATED);
     }

     @Transactional
     @DeleteMapping("/infraciones/{id}/convenio")
     public ResponseEntity<HttpStatus> deleteConvenio(@PathVariable("id") Long id) {
         Optional<Infraccione> infraccionOpt = infracionesRepository.findById(id);

         if (!infraccionOpt.isPresent()) {
             return new ResponseEntity<>(HttpStatus.NOT_FOUND);
         }

         Infraccione infraccion = infraccionOpt.get();

         if (infraccion.getConvenio() == null) {
             return new ResponseEntity<>(HttpStatus.NOT_FOUND);
         }

         infraccion.setConvenio(null);
         infracionesRepository.save(infraccion);

         return new ResponseEntity<>(HttpStatus.NO_CONTENT);
     }
	  
    // Only the dedicated endpoints can create or remove an agreement.
    private boolean sameAgreement(Convenio current, Convenio incoming) {
        if (current == null || incoming == null) {
            return current == incoming;
        }
        if (current.getId() == null || !current.getId().equals(incoming.getId())) {
            return false;
        }
        Set<Long> remaining = new HashSet<>();
        if (current.getCuotas() != null) {
            for (PagosCuotas cuota : current.getCuotas()) {
                remaining.add(cuota.getId());
            }
        }
        if (incoming.getCuotas() != null) {
            for (PagosCuotas cuota : incoming.getCuotas()) {
                if (cuota == null || cuota.getId() == null || !remaining.remove(cuota.getId())) {
                    return false;
                }
            }
        }
        return remaining.isEmpty();
    }

    @PutMapping("/infraciones/{id}")
	  public ResponseEntity<Infraccione> updateTutorial(@PathVariable("id") Long id, @RequestBody Infraccione tutorial) {
	    Optional<Infraccione> tutorialData = infracionesRepository.findById(id);

	    if (tutorialData.isPresent()) {
	    	Infraccione _tutorial = tutorialData.get();
        if (tutorial.getId() != null && !id.equals(tutorial.getId())) {
            return ResponseEntity.badRequest().build();
        }
        if (!sameAgreement(_tutorial.getConvenio(), tutorial.getConvenio())) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
	    _tutorial.setActa(tutorial.getActa());
	    _tutorial.setFecha(tutorial.getFecha());
	    _tutorial.setNombre(tutorial.getNombre());
	    _tutorial.setDireccion(tutorial.getDireccion());
	    _tutorial.setCodigoPostal(tutorial.getCodigoPostal());
	    _tutorial.setLocalidad(tutorial.getLocalidad());
	    _tutorial.setProvincia(tutorial.getProvincia());
	    _tutorial.setDni(tutorial.getDni());
	    _tutorial.setDescripcion(tutorial.getDescripcion());
	    _tutorial.setLugar(tutorial.getLugar());
	    _tutorial.setVehiculo(tutorial.getVehiculo());
	    _tutorial.setDominio(tutorial.getDominio());
	    _tutorial.setAgente(tutorial.getAgente());
	    _tutorial.setActoResolutorio(tutorial.getActoResolutorio());
	    _tutorial.setFechaResolucion(tutorial.getFechaResolucion());
	    _tutorial.setLeyOrdenanza(tutorial.getLeyOrdenanza());
	    _tutorial.setArticulo(tutorial.getArticulo());
	    _tutorial.setInciso(tutorial.getInciso());
	    _tutorial.setValor(tutorial.getValor());
	    _tutorial.setComentario(tutorial.getComentario());
	    _tutorial.setIntervino(tutorial.getIntervino());
	    _tutorial.setNombreTitular(tutorial.getNombreTitular());
	    _tutorial.setDireccionTitular(tutorial.getDireccionTitular());
	    _tutorial.setLocalidadTitular(tutorial.getLocalidadTitular());
	    _tutorial.setCpTitular(tutorial.getCpTitular());
	    _tutorial.setProvinciaTitular(tutorial.getProvinciaTitular());
	    _tutorial.setDniTitular(tutorial.getDniTitular());
	    _tutorial.setUnidadValor(tutorial.getUnidadValor());
	    _tutorial.setCausa(tutorial.getCausa());
	    _tutorial.setChasis(tutorial.getChasis());
	    _tutorial.setMotor(tutorial.getMotor());
	    _tutorial.setConvenio(tutorial.getConvenio());
	    
	   
	     
	      return new ResponseEntity<>(infracionesRepository.save(_tutorial), HttpStatus.OK);
	    } else {
	      return new ResponseEntity<>(HttpStatus.NOT_FOUND);
	    }
	  }
	  
    @PostMapping("/infraciones")
    public ResponseEntity<Infraccione> createTutorial(@RequestBody Infraccione tutorial) {
        Infraccione nueva = new Infraccione();
        nueva.setActa(tutorial.getActa());
        nueva.setFecha(tutorial.getFecha());
        nueva.setNombre(tutorial.getNombre());
        nueva.setDireccion(tutorial.getDireccion());
        nueva.setCodigoPostal(tutorial.getCodigoPostal());
        nueva.setLocalidad(tutorial.getLocalidad());
        nueva.setProvincia(tutorial.getProvincia());
        nueva.setDni(tutorial.getDni());
        nueva.setDescripcion(tutorial.getDescripcion());
        nueva.setLugar(tutorial.getLugar());
        nueva.setVehiculo(tutorial.getVehiculo());
        nueva.setDominio(tutorial.getDominio());
        nueva.setAgente(tutorial.getAgente());
        nueva.setActoResolutorio(tutorial.getActoResolutorio());
        nueva.setFechaResolucion(tutorial.getFechaResolucion());
        nueva.setLeyOrdenanza(tutorial.getLeyOrdenanza());
        nueva.setArticulo(tutorial.getArticulo());
        nueva.setInciso(tutorial.getInciso());
        nueva.setValor(tutorial.getValor());
        nueva.setComentario(tutorial.getComentario());
        nueva.setIntervino(tutorial.getIntervino());
        nueva.setNombreTitular(tutorial.getNombreTitular());
        nueva.setDireccionTitular(tutorial.getDireccionTitular());
        nueva.setLocalidadTitular(tutorial.getLocalidadTitular());
        nueva.setCpTitular(tutorial.getCpTitular());
        nueva.setProvinciaTitular(tutorial.getProvinciaTitular());
        nueva.setDniTitular(tutorial.getDniTitular());
        nueva.setUnidadValor(tutorial.getUnidadValor());
        nueva.setChasis(tutorial.getChasis());
        nueva.setMotor(tutorial.getMotor());

        try {
            return ResponseEntity.status(HttpStatus.CREATED).body(alta.guardar(nueva));
        } catch (AltaInfraccion.NumeracionAgotada ex) {
            log.warn("alta_infraccion_denegada motivo=numeracion_agotada");
            return ResponseEntity.status(HttpStatus.CONFLICT).build();
        } catch (DataAccessException | TransactionException ex) {
            Throwable root = NestedExceptionUtils.getMostSpecificCause(ex);
            log.error("alta_infraccion_fallida tipo={} causa={} codigoSQL={}",
                    ex.getClass().getSimpleName(), root.getClass().getSimpleName(),
                    root instanceof SQLException sql ? sql.getErrorCode() : 0);
            if (ex instanceof PessimisticLockingFailureException) {
                return ResponseEntity.status(HttpStatus.CONFLICT).build();
            }
            return ResponseEntity.internalServerError().build();
        }
    }

	 /* @DeleteMapping("/infraciones/{id}")
	  public ResponseEntity<HttpStatus> deleteTutorial(@PathVariable("id") Long id) {
	    try {
	    	infracionesRepository.deleteById(id);
	      return new ResponseEntity<>(HttpStatus.NO_CONTENT);
	    } catch (Exception e) {
	      return new ResponseEntity<>(HttpStatus.INTERNAL_SERVER_ERROR);
	    }
	  }*/
     @DeleteMapping("/infraciones/{id}")
     public ResponseEntity<HttpStatus> deleteInfraccion(@PathVariable("id") Long id) {
         try {
             Optional<Infraccione> opt = infracionesRepository.findWithEntregasById(id);

             if (!opt.isPresent()) {
                 return new ResponseEntity<>(HttpStatus.NOT_FOUND);
             }

             Infraccione infr = opt.get();

             // Limpia tabla intermedia infracciones_entregas
             infr.getEntregas().clear();
             infracionesRepository.save(infr);

             // Borra la infracción
             infracionesRepository.deleteById(id);

             return new ResponseEntity<>(HttpStatus.NO_CONTENT);
         } catch (Exception e) {
             return new ResponseEntity<>(HttpStatus.INTERNAL_SERVER_ERROR);
         }
     }

}
