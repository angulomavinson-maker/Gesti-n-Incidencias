package com.example.Gestion.config;

import com.example.Gestion.entity.*;
import com.example.Gestion.repository.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
public class DataLoader {

    @Value("${app.seed.demo:true}")
    private boolean seedDemo;

    @Value("${app.bootstrap.org.name:Organización Principal}")
    private String bootstrapOrgName;

    @Value("${app.bootstrap.org.sector:OTRO}")
    private String bootstrapOrgSector;

    @Value("${app.bootstrap.org.color:#3b82f6}")
    private String bootstrapOrgColor;

    @Value("${app.bootstrap.admin.name:Super Administrador}")
    private String bootstrapAdminName;

    @Value("${app.bootstrap.admin.documento:9000000000}")
    private String bootstrapAdminDocumento;

    @Value("${app.bootstrap.admin.email:}")
    private String bootstrapAdminEmail;

    @Value("${app.bootstrap.admin.password:}")
    private String bootstrapAdminPassword;

    @Bean
    CommandLineRunner initData(
            RolRepository rolRepo,
            OrganizacionRepository orgRepo,
            AreaAtencionRepository areaRepo,
            UsuarioRepository usuarioRepo,
            TipoIncidenciaRepository tipoRepo,
            UbicacionRepository ubicacionRepo,
            PasswordEncoder passwordEncoder) {

        return args -> {
            // 1. Roles neutros globales (siempre requeridos en cualquier entorno)
            Rol rolReportante = obtenerOCrearRol(rolRepo, "REPORTANTE");
            Rol rolTecnico = obtenerOCrearRol(rolRepo, "TECNICO");
            Rol rolAdmin = obtenerOCrearRol(rolRepo, "ADMINISTRADOR");
            Rol rolSuperAdmin = obtenerOCrearRol(rolRepo, "SUPER_ADMIN");

            if (!seedDemo) {
                inicializarSuperAdminProduccion(orgRepo, usuarioRepo, passwordEncoder, rolSuperAdmin);
                return;
            }

            // 2. Organizaciones de ejemplo multi-sector (solo en modo demo / desarrollo)
            Organizacion hospital = obtenerOCrearOrganizacion(
                    orgRepo, "Hospital Central", Organizacion.Sector.SALUD, "#0ea5e9");
            Organizacion restaurante = obtenerOCrearOrganizacion(
                    orgRepo, "Restaurante Sabores", Organizacion.Sector.RESTAURANTE, "#f59e0b");

            // 3. Áreas de atención por organización
            AreaAtencion areaEquiposMedicos = obtenerOCrearArea(
                    areaRepo, "Equipos Médicos", "Soporte biomédico y monitores clínicos", hospital);
            AreaAtencion areaInfraHospital = obtenerOCrearArea(
                    areaRepo, "Infraestructura Hospitalaria", "Gases medicinales, electricidad y climatización", hospital);
            AreaAtencion areaTiHospital = obtenerOCrearArea(
                    areaRepo, "Sistemas TI", "Redes clínicas e historia clínica electrónica", hospital);

            AreaAtencion areaRefriGas = obtenerOCrearArea(
                    areaRepo, "Refrigeración y Gas", "Cuartos fríos, congeladores y redes de gas", restaurante);
            AreaAtencion areaCocina = obtenerOCrearArea(
                    areaRepo, "Mantenimiento Cocina", "Estufas, hornos y extractores industriales", restaurante);
            AreaAtencion areaSalon = obtenerOCrearArea(
                    areaRepo, "Salón y Servicio", "Iluminación, mobiliario y climatización de comedor", restaurante);

            // 4. Usuarios por organización + Super Admin global
            crearOActualizarDemo(usuarioRepo, passwordEncoder,
                    "Super Administrador Global", "9000000000", "superadmin@plataforma.com", "super123",
                    rolSuperAdmin, hospital, null);

            // Hospital Central
            crearOActualizarDemo(usuarioRepo, passwordEncoder,
                    "Admin Hospital Central", "1000000001", "admin@hospital.org", "admin123",
                    rolAdmin, hospital, null);
            crearOActualizarDemo(usuarioRepo, passwordEncoder,
                    "Ing. Biomédico Andrés López", "1000000002", "tecnico@hospital.org", "tecnico123",
                    rolTecnico, hospital, areaEquiposMedicos);
            crearOActualizarDemo(usuarioRepo, passwordEncoder,
                    "Dra. Laura Méndez", "1000000003", "reportante@hospital.org", "reportante123",
                    rolReportante, hospital, null);

            // Restaurante Sabores
            crearOActualizarDemo(usuarioRepo, passwordEncoder,
                    "Admin Restaurante Sabores", "2000000001", "admin@restaurante.com", "admin123",
                    rolAdmin, restaurante, null);
            crearOActualizarDemo(usuarioRepo, passwordEncoder,
                    "Técnico Refrigeración Diego Pérez", "2000000002", "tecnico@restaurante.com", "tecnico123",
                    rolTecnico, restaurante, areaRefriGas);
            crearOActualizarDemo(usuarioRepo, passwordEncoder,
                    "Chef Carlos Ruiz", "2000000003", "reportante@restaurante.com", "reportante123",
                    rolReportante, restaurante, null);

            // 5. Tipos de incidencia por organización
            if (tipoRepo.findByOrganizacionIdOrderByNombreAsc(hospital.getId()).isEmpty()) {
                tipoRepo.save(new TipoIncidencia("Falla monitor vital", TipoIncidencia.Prioridad.ALTA, hospital, areaEquiposMedicos));
                tipoRepo.save(new TipoIncidencia("Fuga de oxígeno medicinal", TipoIncidencia.Prioridad.CRITICA, hospital, areaInfraHospital));
                tipoRepo.save(new TipoIncidencia("Falla red historia clínica", TipoIncidencia.Prioridad.ALTA, hospital, areaTiHospital));
                tipoRepo.save(new TipoIncidencia("Mantenimiento mobiliario clínico", TipoIncidencia.Prioridad.BAJA, hospital, areaInfraHospital));
            }

            if (tipoRepo.findByOrganizacionIdOrderByNombreAsc(restaurante.getId()).isEmpty()) {
                tipoRepo.save(new TipoIncidencia("Fuga de gas", TipoIncidencia.Prioridad.CRITICA, restaurante, areaRefriGas));
                tipoRepo.save(new TipoIncidencia("Falla de refrigeración", TipoIncidencia.Prioridad.ALTA, restaurante, areaRefriGas));
                tipoRepo.save(new TipoIncidencia("Equipo de cocina averiado", TipoIncidencia.Prioridad.MEDIA, restaurante, areaCocina));
                tipoRepo.save(new TipoIncidencia("Iluminación / mobiliario salón", TipoIncidencia.Prioridad.BAJA, restaurante, areaSalon));
            }

            // 6. Ubicaciones por organización (con zona, nivel y esCritico)
            if (ubicacionRepo.findByOrganizacionIdOrderByZonaAscNivelAscEspacioAsc(hospital.getId()).isEmpty()) {
                ubicacionRepo.save(new Ubicacion("Pabellón Norte", "Piso 3", "UCI Adultos", "Área Médica Crítica", true, hospital));
                ubicacionRepo.save(new Ubicacion("Pabellón Norte", "Piso 2", "Quirófano 2", "Sala Quirúrgica", true, hospital));
                ubicacionRepo.save(new Ubicacion("Torre Consultorios", "Piso 1", "Consultorio 104", "Consulta Externa", false, hospital));
                ubicacionRepo.save(new Ubicacion("Pabellón Sur", "Sótano 1", "Farmacia Central", "Almacenamiento Clínico", false, hospital));
            }

            if (ubicacionRepo.findByOrganizacionIdOrderByZonaAscNivelAscEspacioAsc(restaurante.getId()).isEmpty()) {
                ubicacionRepo.save(new Ubicacion("Cocina Principal", "Piso 1", "Estación Caliente", "Cocina Industrial", true, restaurante));
                ubicacionRepo.save(new Ubicacion("Zona Almacén", "Sótano 1", "Cuarto Frío 1", "Refrigeración", true, restaurante));
                ubicacionRepo.save(new Ubicacion("Salón Principal", "Piso 1", "Mesa 12", "Comedor", false, restaurante));
                ubicacionRepo.save(new Ubicacion("Terraza", "Mezzanine", "Barra Exterior", "Área de Servicio", false, restaurante));
            }

            System.out.println("Datos iniciales multi-organización cargados correctamente.");
        };
    }

    private void inicializarSuperAdminProduccion(OrganizacionRepository orgRepo,
                                                 UsuarioRepository usuarioRepo,
                                                 PasswordEncoder passwordEncoder,
                                                 Rol rolSuperAdmin) {
        if (bootstrapAdminEmail == null || bootstrapAdminEmail.isBlank()
                || bootstrapAdminPassword == null || bootstrapAdminPassword.isBlank()) {
            return;
        }
        String correo = bootstrapAdminEmail.trim();
        if (usuarioRepo.findByCorreo(correo) != null) {
            return;
        }

        Organizacion.Sector sector;
        try {
            sector = Organizacion.Sector.valueOf(bootstrapOrgSector.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            sector = Organizacion.Sector.OTRO;
        }

        String orgNombre = (bootstrapOrgName == null || bootstrapOrgName.isBlank())
                ? "Organización Principal"
                : bootstrapOrgName.trim();
        String color = (bootstrapOrgColor == null || bootstrapOrgColor.isBlank())
                ? "#3b82f6"
                : bootstrapOrgColor.trim();
        Organizacion org = obtenerOCrearOrganizacion(orgRepo, orgNombre, sector, color);

        Usuario superAdmin = new Usuario();
        superAdmin.setNombre((bootstrapAdminName == null || bootstrapAdminName.isBlank())
                ? "Super Administrador"
                : bootstrapAdminName.trim());
        superAdmin.setDocumento((bootstrapAdminDocumento == null || bootstrapAdminDocumento.isBlank())
                ? "9000000000"
                : bootstrapAdminDocumento.trim());
        superAdmin.setCorreo(correo);
        superAdmin.setEstado(Usuario.EstadoUsuario.ACTIVO);
        superAdmin.setRol(rolSuperAdmin);
        superAdmin.setOrganizacion(org);
        superAdmin.setAreaAtencion(null);
        superAdmin.setClaveHash(passwordEncoder.encode(bootstrapAdminPassword));
        usuarioRepo.save(superAdmin);

        System.out.println("Super Administrador inicial de producción creado para: " + correo);
    }

    private Rol obtenerOCrearRol(RolRepository rolRepo, String nombre) {
        Rol rol = rolRepo.findByNombre(nombre);
        return rol != null ? rol : rolRepo.save(new Rol(nombre));
    }

    private Organizacion obtenerOCrearOrganizacion(OrganizacionRepository orgRepo,
                                                   String nombre,
                                                   Organizacion.Sector sector,
                                                   String color) {
        Organizacion org = orgRepo.findByNombre(nombre);
        return org != null ? org : orgRepo.save(new Organizacion(nombre, sector, color));
    }

    private AreaAtencion obtenerOCrearArea(AreaAtencionRepository areaRepo,
                                           String nombre,
                                           String descripcion,
                                           Organizacion org) {
        AreaAtencion area = areaRepo.findByNombreAndOrganizacionId(nombre, org.getId());
        return area != null ? area : areaRepo.save(new AreaAtencion(nombre, descripcion, org));
    }

    private void crearOActualizarDemo(UsuarioRepository usuarioRepo,
                                      PasswordEncoder passwordEncoder,
                                      String nombre,
                                      String documento,
                                      String correo,
                                      String rawPassword,
                                      Rol rol,
                                      Organizacion org,
                                      AreaAtencion area) {
        if (rol == null || org == null) {
            return;
        }
        Usuario usuario = usuarioRepo.findByCorreo(correo);
        if (usuario == null) {
            usuario = new Usuario();
            usuario.setNombre(nombre);
            usuario.setDocumento(documento);
            usuario.setCorreo(correo);
            usuario.setEstado(Usuario.EstadoUsuario.ACTIVO);
            usuario.setRol(rol);
            usuario.setOrganizacion(org);
            usuario.setAreaAtencion(area);
            usuario.setClaveHash(passwordEncoder.encode(rawPassword));
            usuarioRepo.save(usuario);
        } else if (usuario.getClaveHash() == null || usuario.getClaveHash().contains("dummy")) {
            usuario.setClaveHash(passwordEncoder.encode(rawPassword));
            usuarioRepo.save(usuario);
        }
    }
}
