package com.bezkoder.spring.data.jpa.pagingsorting.controller;


import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

import java.sql.Connection;
import java.sql.SQLException;

import java.text.NumberFormat;
import java.time.Year;
import java.util.*;

import jakarta.servlet.http.HttpServletResponse;
import javax.sql.DataSource;

import com.bezkoder.spring.data.jpa.pagingsorting.model.Entrega;
import com.bezkoder.spring.data.jpa.pagingsorting.model.PagosCuotas;
import com.bezkoder.spring.data.jpa.pagingsorting.repository.PagosCuotasRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import org.springframework.web.bind.annotation.RestController;

import com.bezkoder.spring.data.jpa.pagingsorting.model.Infraccione;
import com.bezkoder.spring.data.jpa.pagingsorting.repository.InfracionesRepository;

import net.sf.jasperreports.engine.JREmptyDataSource;
import net.sf.jasperreports.engine.JRException;
import net.sf.jasperreports.engine.JasperCompileManager;
import net.sf.jasperreports.engine.JasperExportManager;
import net.sf.jasperreports.engine.JasperFillManager;
import net.sf.jasperreports.engine.JasperPrint;
import net.sf.jasperreports.engine.JasperReport;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@RestController



public class PdfController {
	@Autowired
	DataSource datasource;
	 
	 @Autowired
		InfracionesRepository infracionesRepository;

    @Autowired
    PagosCuotasRepository pagosCuotasRepository;

    private Infraccione requireInfraccion(Long id) {
        return infracionesRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    private JasperReport compile(String template) throws IOException, JRException {
        try (InputStream stream = getClass().getResourceAsStream("/reports/" + template)) {
            if (stream == null) {
                throw new IOException("Missing report template: " + template);
            }
            return JasperCompileManager.compileReport(stream);
        }
    }

    @GetMapping(value = "/api/portada/{id}")
    public void getDocument(HttpServletResponse response, @PathVariable("id") Long id)
            throws IOException, JRException, SQLException {

        Infraccione infraccion = requireInfraccion(id);

        Map<String, Object> para = new HashMap<>();
        para.put("causa", infraccion.getCausa());
        para.put("nombre", infraccion.getNombre());
        para.put("acta", infraccion.getActa());
        para.put("ley_ordenanza", infraccion.getLeyOrdenanza());
        para.put("articulo", infraccion.getArticulo());

        // ✅ año actual
        para.put("anio", String.valueOf(Year.now().getValue())); // o Year.now().getValue() si en JRXML es Integer

        para.put("descripcion", infraccion.getDescripcion());
        para.put("acto_resolutorio", infraccion.getActoResolutorio());
        para.put("fecha", infraccion.getFecha());

        JasperReport jasperReport = compile("PortadaJuzgado2.jrxml");
        JasperPrint jasperPrint = JasperFillManager.fillReport(jasperReport, para, new JREmptyDataSource());

        response.setContentType("application/pdf");
        response.addHeader("Content-Disposition", "inline; filename=abono" + id + ".pdf;");

        try (OutputStream outStream = response.getOutputStream()) {
            JasperExportManager.exportReportToPdfStream(jasperPrint, outStream);
        }
    }
	 
@GetMapping(value = "/api/cedula/{id}")
	
	public void getDocumentcedula(HttpServletResponse response,@PathVariable("id") Long id) throws IOException, JRException, SQLException {
	
		Infraccione infraccion= requireInfraccion(id);
		Map <String,Object> para = new HashMap<>();
		para.put("causa", infraccion.getCausa());
		para.put("nombre", infraccion.getNombre());
		para.put("acta", infraccion.getActa());
		para.put("ley_ordenanza", infraccion.getLeyOrdenanza());
		para.put("articulo", infraccion.getArticulo());
		para.put("dominio",infraccion.getDominio());
		para.put("fecha", infraccion.getFecha());
		para.put("direccion", infraccion.getDireccion());
		para.put("localidad", infraccion.getLocalidad());
		para.put("provincia", infraccion.getProvincia());
		para.put("codigo_postal", infraccion.getCodigoPostal());
		
		JasperReport jasperReport = compile("Cedula2026.jrxml");
		JasperPrint jasperPrint = JasperFillManager.fillReport(jasperReport, para,new JREmptyDataSource());
		
		response.setContentType("application/pdf");
		response.addHeader("Content-Disposition", "inline; filename=cedula"+id+".pdf;");
		
		JasperExportManager.exportReportToPdfStream(jasperPrint, response.getOutputStream());
	}


@GetMapping(value = "/api/cedulatitular/{id}")

public void getDocumentcedulaTitular(HttpServletResponse response,@PathVariable("id") Long id) throws IOException, JRException, SQLException {

	Infraccione infraccion= requireInfraccion(id);
	Map <String,Object> para = new HashMap<>();
	para.put("causa", infraccion.getCausa());
	para.put("nombre", infraccion.getNombreTitular());
	para.put("acta", infraccion.getActa());
	para.put("ley_ordenanza", infraccion.getLeyOrdenanza());
	para.put("articulo", infraccion.getArticulo());
	para.put("dominio",infraccion.getDominio());
	para.put("fecha", infraccion.getFecha());
	para.put("direccion", infraccion.getDireccionTitular());
	para.put("localidad", infraccion.getLocalidadTitular());
	para.put("provincia", infraccion.getProvinciaTitular());
	para.put("codigo_postal", infraccion.getCpTitular());
	
	JasperReport jasperReport = compile("Cedula2026.jrxml");
	JasperPrint jasperPrint = JasperFillManager.fillReport(jasperReport, para,new JREmptyDataSource());
	
	response.setContentType("application/pdf");
	response.addHeader("Content-Disposition", "inline; filename=cedulatitular"+id+".pdf;");
	
	JasperExportManager.exportReportToPdfStream(jasperPrint, response.getOutputStream());
}

@GetMapping(value = "/api/oficio/{id}")
public void getDocumentOficio(HttpServletResponse response, @PathVariable("id") Long id)
        throws IOException, JRException {

    Infraccione infraccion = infracionesRepository.findWithEntregasById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Infracción no encontrada: " + id));
    // ✅ checks (boolean nunca-null)
    boolean colocarDominio   = hasEntrega(infraccion, "DOMINIO");
    boolean colocarEscape    = hasEntrega(infraccion, "ESCAPE");
    boolean colocarSeguridad = hasEntrega(infraccion, "SEGURIDAD");
    boolean porAcarreo       = hasEntrega(infraccion, "ACARREO");

    Map<String, Object> para = new HashMap<>();
    para.put("causa", infraccion.getCausa());
    para.put("nombre", infraccion.getNombreTitular());
    para.put("acta", infraccion.getActa());
    para.put("ley_ordenanza", infraccion.getLeyOrdenanza());
    para.put("dominio", infraccion.getDominio());
    para.put("dni", infraccion.getDniTitular());
    para.put("vehiculo", infraccion.getVehiculo());
    para.put("motor", infraccion.getMotor());
    para.put("chasis", infraccion.getChasis());
    para.put("agente", infraccion.getAgente());

    // ✅ NUEVOS parámetros del JRXML
    para.put("pColocarDominio", colocarDominio);
    para.put("pColocarEscape", colocarEscape);
    para.put("pColocarSeguridad", colocarSeguridad);
    para.put("pPorAcarreo", porAcarreo);

    // ✅ Observaciones específicas de entrega (tu nuevo campo)
    para.put("pObservaciones", safeString(infraccion.getObservacionesEntrega()));

    JasperReport jasperReport = compile("oficionuevo.jrxml");
    JasperPrint jasperPrint = JasperFillManager.fillReport(jasperReport, para, new JREmptyDataSource());

    response.setContentType("application/pdf");
    response.addHeader("Content-Disposition", "inline; filename=oficio_" + id + ".pdf;");

    try (OutputStream outStream = response.getOutputStream()) {
        JasperExportManager.exportReportToPdfStream(jasperPrint, outStream);
    }
}
    private boolean hasEntrega(Infraccione infraccion, String keyword) {
        if (infraccion.getEntregas() == null || infraccion.getEntregas().isEmpty()) return false;

        String k = keyword.trim().toUpperCase(Locale.ROOT);

        return infraccion.getEntregas().stream()
                .filter(Objects::nonNull)
                .map(Entrega::getNombre)
                .filter(Objects::nonNull)
                .map(s -> s.trim().toUpperCase(Locale.ROOT))
                .anyMatch(nombre -> nombre.contains(k));
    }

    private String safeString(String s) {
        return (s == null) ? "" : s;
    }


@GetMapping(value = "/api/recibo/{id}")

public void getDocumentrecibo(HttpServletResponse response,@PathVariable("id") Long id) throws IOException, JRException, SQLException {
	Locale arg = Locale.forLanguageTag("es-AR");
	Currency pesos = Currency.getInstance(arg);
	NumberFormat pesoFormat = NumberFormat.getCurrencyInstance(arg);
	Infraccione infraccion= requireInfraccion(id);
	double valores= Float.parseFloat(infraccion.getValor());
	Map <String,Object> para = new HashMap<>();
	para.put("causa", infraccion.getCausa());
	para.put("nombre", infraccion.getNombre());
	para.put("acta", infraccion.getActa());
	para.put("ley_ordenanza", infraccion.getLeyOrdenanza());
	para.put("articulo", infraccion.getArticulo());
	para.put("inciso", infraccion.getInciso());
	para.put("dni",infraccion.getDni());
	para.put("fecha", infraccion.getFecha());
	para.put("direccion", infraccion.getDireccion());
	para.put("localidad", infraccion.getLocalidad());
	para.put("provincia", infraccion.getProvincia());
	para.put("valor", pesoFormat.format(valores));
	
	
	JasperReport jasperReport = compile("recibo.jrxml");
	JasperPrint jasperPrint = JasperFillManager.fillReport(jasperReport, para,new JREmptyDataSource());
	
	response.setContentType("application/pdf");
	response.addHeader("Content-Disposition", "inline; filename=cedulatitular"+id+".pdf;");
	
	JasperExportManager.exportReportToPdfStream(jasperPrint, response.getOutputStream());
}

@GetMapping(value = "/api/recibocuotas/{id}")

public void getDocumentreciboCuotas(HttpServletResponse response,@PathVariable("id") Long id) throws IOException, JRException, SQLException {
	Locale arg = Locale.forLanguageTag("es-AR");
	Currency pesos = Currency.getInstance(arg);
	NumberFormat pesoFormat = NumberFormat.getCurrencyInstance(arg);
	Infraccione infraccion= requireInfraccion(id);
    if (infraccion.getConvenio() == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
	Map <String,Object> para = new HashMap<>();
	para.put("causa", infraccion.getCausa());
	para.put("nombre", infraccion.getNombre());
	para.put("acta", infraccion.getActa());
	para.put("ley_ordenanza", infraccion.getLeyOrdenanza());
	para.put("articulo", infraccion.getArticulo());
	para.put("inciso", infraccion.getInciso());
	para.put("dni",infraccion.getDni());
	para.put("fecha", infraccion.getFecha());
	para.put("direccion", infraccion.getDireccion());
	para.put("localidad", infraccion.getLocalidad());
	para.put("provincia", infraccion.getProvincia());
	para.put("valor", pesoFormat.format(infraccion.getConvenio().getValor_cuota()));
	
	
	
	
	JasperReport jasperReport = compile("recibo.jrxml");
	JasperPrint jasperPrint = JasperFillManager.fillReport(jasperReport, para,new JREmptyDataSource());
	
	response.setContentType("application/pdf");
	response.addHeader("Content-Disposition", "inline; filename=cedulatitular"+id+".pdf;");
	
	JasperExportManager.exportReportToPdfStream(jasperPrint, response.getOutputStream());
}

@GetMapping(value = "/api/recibocuotas/{id}/{cuotaId}")
public void getDocumentreciboCuota(
        HttpServletResponse response,
        @PathVariable("id") Long id,
        @PathVariable("cuotaId") Long cuotaId
) throws IOException, JRException, SQLException {
    Locale arg = Locale.forLanguageTag("es-AR");
    NumberFormat pesoFormat = NumberFormat.getCurrencyInstance(arg);

    Infraccione infraccion = infracionesRepository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Infraccion no encontrada: " + id));

    PagosCuotas cuota = pagosCuotasRepository.findById(cuotaId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Cuota no encontrada: " + cuotaId));

    if (cuota.getConvenio() == null
            || cuota.getConvenio().getInfracciones() == null
            || !id.equals(cuota.getConvenio().getInfracciones().getId())) {
        throw new ResponseStatusException(HttpStatus.NOT_FOUND, "La cuota no pertenece a la infraccion indicada");
    }

    Map<String, Object> para = new HashMap<>();
    para.put("causa", infraccion.getCausa());
    para.put("nombre", infraccion.getNombre());
    para.put("acta", infraccion.getActa());
    para.put("ley_ordenanza", infraccion.getLeyOrdenanza());
    para.put("articulo", infraccion.getArticulo());
    para.put("inciso", infraccion.getInciso());
    para.put("dni", infraccion.getDni());
    para.put("fecha", new java.sql.Date(cuota.getFecha_pago().getTime()));
    para.put("direccion", infraccion.getDireccion());
    para.put("localidad", infraccion.getLocalidad());
    para.put("provincia", infraccion.getProvincia());
    para.put("valor", pesoFormat.format(infraccion.getConvenio().getValor_cuota()));

    JasperReport jasperReport = compile("recibo.jrxml");
    JasperPrint jasperPrint = JasperFillManager.fillReport(jasperReport, para, new JREmptyDataSource());

    response.setContentType("application/pdf");
    response.addHeader("Content-Disposition", "inline; filename=recibo_cuota_" + cuotaId + ".pdf;");

    JasperExportManager.exportReportToPdfStream(jasperPrint, response.getOutputStream());
}

@GetMapping(value = "/api/reciboanticipo/{id}")

public void getDocumentreciboAnticipo(HttpServletResponse response,@PathVariable("id") Long id) throws IOException, JRException, SQLException {
	Locale arg = Locale.forLanguageTag("es-AR");
	Currency pesos = Currency.getInstance(arg);
	NumberFormat pesoFormat = NumberFormat.getCurrencyInstance(arg);
	Infraccione infraccion= requireInfraccion(id);
    if (infraccion.getConvenio() == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
	Map <String,Object> para = new HashMap<>();
	para.put("causa", infraccion.getCausa());
	para.put("nombre", infraccion.getNombre());
	para.put("acta", infraccion.getActa());
	para.put("ley_ordenanza", infraccion.getLeyOrdenanza());
	para.put("articulo", infraccion.getArticulo());
	para.put("inciso", infraccion.getInciso());
	para.put("dni",infraccion.getDni());
	para.put("fecha", infraccion.getFecha());
	para.put("direccion", infraccion.getDireccion());
	para.put("localidad", infraccion.getLocalidad());
	para.put("provincia", infraccion.getProvincia());
	para.put("valor",pesoFormat.format(infraccion.getConvenio().getAnticipo()));
	
	
	
	
	JasperReport jasperReport = compile("recibo.jrxml");
	JasperPrint jasperPrint = JasperFillManager.fillReport(jasperReport, para,new JREmptyDataSource());
	
	response.setContentType("application/pdf");
	response.addHeader("Content-Disposition", "inline; filename=cedulatitular"+id+".pdf;");
	
	JasperExportManager.exportReportToPdfStream(jasperPrint, response.getOutputStream());
}
@GetMapping(value = "/api/convenio/{id}")

public void getDocumentconvenio(HttpServletResponse response,@PathVariable("id") Long id) throws IOException, JRException, SQLException {

	Infraccione infraccion= requireInfraccion(id);
    if (infraccion.getConvenio() == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
	Map <String,Object> para = new HashMap<>();
	para.put("nro_causa", infraccion.getCausa());
	para.put("nombre", infraccion.getNombre());
	para.put("id_convenio", infraccion.getConvenio().getId());
	para.put("valor_cuota", infraccion.getConvenio().getValor_cuota());
	para.put("cant_cuotas", infraccion.getConvenio().getCant_cuotas());
	para.put("anticipo", infraccion.getConvenio().getAnticipo());
	para.put("dni",infraccion.getDni());
	para.put("fecha", infraccion.getFecha());
	para.put("domicilio", infraccion.getDireccion());
	para.put("localidad", infraccion.getLocalidad());
	para.put("provincia", infraccion.getProvincia());
	para.put("valor", infraccion.getValor());
	
	JasperReport jasperReport = compile("Convenio.jrxml");
	JasperPrint jasperPrint;
    try (Connection connection = datasource.getConnection()) {
        jasperPrint = JasperFillManager.fillReport(jasperReport, para, connection);
    }
	
	response.setContentType("application/pdf");
	response.addHeader("Content-Disposition", "inline; filename=cedulatitular"+id+".pdf;");
	
	JasperExportManager.exportReportToPdfStream(jasperPrint, response.getOutputStream());
}
	
}
