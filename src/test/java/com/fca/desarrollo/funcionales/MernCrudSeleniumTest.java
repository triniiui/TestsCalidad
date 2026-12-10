package com.fca.desarrollo.funcionales;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.MethodOrderer.OrderAnnotation;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

@TestMethodOrder(OrderAnnotation.class)
@DisplayName("Pruebas funcionales MERN CRUD")
class MernCrudSeleniumTest {

    private static final String URL = "https://mern-crud-mpfr.onrender.com/";
    private static final By ACTIVE_MODAL = By.cssSelector(".ui.modal.active");
    private static final By TABLE_BODY = By.cssSelector("table tbody");

    private WebDriver driver;
    private WebDriverWait wait;
    private String emailDePrueba;

    @BeforeEach
    void abrirAplicacion() {
        driver = new ChromeDriver(new ChromeOptions().addArguments("--start-maximized"));
        wait = new WebDriverWait(driver, Duration.ofSeconds(20));
        driver.get(URL);
        wait.until(ExpectedConditions.elementToBeClickable(
                By.xpath("//button[normalize-space()='Add New']")));
        wait.until(ExpectedConditions.presenceOfElementLocated(TABLE_BODY));
    }

    @AfterEach
    void cerrarNavegadorYLimpiarUsuario() {
        if (driver == null) {
            return;
        }
        try {
            limpiarUsuarioDePrueba();
        } finally {
            driver.quit();
        }
    }

    @Test
    @Order(1)
    @DisplayName("1. Crear usuario - camino feliz")
    void crearUsuarioCaminoFeliz() {
        String nombre = "Prueba Selenium";
        String email = nuevoEmail();
        crearUsuario(nombre, email, "28", "Female");

        comprobarMensaje("Successfully added!");
        comprobarDatosUsuario(buscarUsuarioEnTabla(email), nombre, email, "28", "f");
    }

    @Test
    @Order(2)
    @DisplayName("2. Crear usuario - camino no feliz con correo repetido")
    void crearUsuarioConCorreoRepetido() {
        String nombre = "Usuario Original";
        String email = nuevoEmail();
        crearUsuario(nombre, email, "30", "Male");
        comprobarMensaje("Successfully added!");

        completarFormulario("Usuario Duplicado", email, "31", "Female");
        pulsarBotonDelModal("Add");

        comprobarMensaje("That email is already taken.");
        assertEquals(1, driver.findElements(filaPorEmail(email)).size());
        comprobarDatosUsuario(buscarUsuarioEnTabla(email), nombre, email, "30", "m");
    }

    @Test
    @Order(3)
    @DisplayName("3. Actualizar usuario - camino feliz")
    void actualizarUsuarioCaminoFeliz() {
        String email = nuevoEmail();
        crearUsuario("Usuario Original", email, "30", "Male");
        comprobarMensaje("Successfully added!");
        cerrarModal();

        abrirEdicion(email);
        completarFormulario("Usuario Actualizado", email, "35", "Female");
        pulsarBotonDelModal("Save");

        comprobarMensaje("Successfully updated!");
        comprobarDatosUsuario(buscarUsuarioEnTabla(email), "Usuario Actualizado", email, "35", "f");
    }

    @Test
    @Order(4)
    @DisplayName("4. Actualizar usuario - camino no feliz con correo inválido")
    void actualizarUsuarioConCorreoInvalido() {
        String nombre = "Usuario Sin Cambios";
        String email = nuevoEmail();
        crearUsuario(nombre, email, "30", "Male");
        comprobarMensaje("Successfully added!");
        cerrarModal();

        abrirEdicion(email);
        WebElement campoEmail = campo("email");
        campoEmail.clear();
        campoEmail.sendKeys("correo-invalido");
        wait.until(d -> "correo-invalido".equals(campoEmail.getDomProperty("value")));

        JavascriptExecutor javascript = (JavascriptExecutor) driver;
        assertTrue((Boolean) javascript.executeScript(
                "return arguments[0].validity.typeMismatch;", campoEmail),
                "El campo email no reportó typeMismatch; valor recibido: "
                        + campoEmail.getDomProperty("value"));
        String mensajeValidacion = (String) javascript.executeScript(
                "return arguments[0].validationMessage;", campoEmail);
        assertFalse(mensajeValidacion.isBlank());
        assertTrue(mensajeValidacion.contains("correo-invalido"));

        pulsarBotonDelModal("Save");
        assertTrue(driver.findElement(ACTIVE_MODAL).isDisplayed());
        comprobarDatosUsuario(buscarUsuarioEnTabla(email), nombre, email, "30", "m");
    }

    @Test
    @Order(5)
    @DisplayName("5. Borrar usuario")
    void borrarUsuario() {
        String nombre = "Usuario Para Borrar";
        String email = nuevoEmail();
        crearUsuario(nombre, email, "30", "Male");
        comprobarMensaje("Successfully added!");
        cerrarModal();

        buscarUsuarioEnTabla(email)
                .findElement(By.xpath(".//button[normalize-space()='Delete']")).click();
        WebElement confirmacion = wait.until(
                ExpectedConditions.visibilityOfElementLocated(ACTIVE_MODAL));
        assertTrue(confirmacion.getText().contains("Are you sure you want to delete"));
        assertTrue(confirmacion.getText().contains(nombre));
        confirmacion.findElement(By.xpath(".//button[normalize-space()='Yes']")).click();

        wait.until(ExpectedConditions.numberOfElementsToBe(filaPorEmail(email), 0));
    }

    @Test
    @Order(6)
    @DisplayName("6. Buscar usuario en la tabla")
    void buscarUsuarioEnLaTabla() {
        String nombre = "Usuario Para Buscar";
        String email = nuevoEmail();
        crearUsuario(nombre, email, "27", "Male");
        comprobarMensaje("Successfully added!");

        comprobarDatosUsuario(buscarUsuarioEnTabla(email), nombre, email, "27", "m");
    }

    private void crearUsuario(String nombre, String email, String edad, String genero) {
        emailDePrueba = email;
        driver.findElement(By.xpath("//button[normalize-space()='Add New']")).click();
        wait.until(ExpectedConditions.visibilityOfElementLocated(ACTIVE_MODAL));
        completarFormulario(nombre, email, edad, genero);
        pulsarBotonDelModal("Add");
    }

    private void completarFormulario(String nombre, String email, String edad, String genero) {
        campo("name").clear();
        campo("name").sendKeys(nombre);
        campo("email").clear();
        campo("email").sendKeys(email);
        campo("age").clear();
        campo("age").sendKeys(edad);

        driver.findElement(By.cssSelector(".ui.modal.active .ui.dropdown")).click();
        By opcionGenero = By.cssSelector(
                ".ui.modal.active .ui.dropdown .menu .item[role='option']");
        wait.until(d -> d.findElements(opcionGenero).stream()
                .anyMatch(opcion -> opcion.isDisplayed() && opcion.getText().equals(genero)));
        driver.findElements(opcionGenero).stream()
                .filter(opcion -> opcion.isDisplayed() && opcion.getText().equals(genero))
                .findFirst()
                .orElseThrow(() -> new AssertionError("No se encontró el género: " + genero))
                .click();
        wait.until(ExpectedConditions.textToBePresentInElementLocated(
                By.cssSelector(".ui.modal.active .ui.dropdown > .text"), genero));
    }

    private void pulsarBotonDelModal(String texto) {
        driver.findElement(ACTIVE_MODAL)
                .findElement(By.xpath(".//button[normalize-space()='" + texto + "']")).click();
    }

    private void comprobarMensaje(String textoEsperado) {
        wait.until(d -> d.findElements(By.cssSelector(".ui.message")).stream()
                .filter(WebElement::isDisplayed)
                .map(WebElement::getText)
                .anyMatch(texto -> texto.contains(textoEsperado)));
    }

    private WebElement campo(String nombre) {
        return driver.findElement(By.cssSelector(
                ".ui.modal.active input[name='" + nombre + "']"));
    }

    private void cerrarModal() {
        driver.findElement(By.cssSelector(".ui.modal.active .close.icon")).click();
        wait.until(ExpectedConditions.invisibilityOfElementLocated(ACTIVE_MODAL));
    }

    private void abrirEdicion(String email) {
        buscarUsuarioEnTabla(email)
                .findElement(By.xpath(".//button[normalize-space()='Edit']")).click();
        wait.until(d -> email.equals(campo("email").getDomProperty("value")));
    }

    private WebElement buscarUsuarioEnTabla(String email) {
        return wait.until(d -> d.findElements(filaPorEmail(email)).stream()
                .findFirst()
                .orElse(null));
    }

    private By filaPorEmail(String email) {
        return By.xpath("//table//tbody/tr[td[normalize-space()='" + email + "']]");
    }

    private void comprobarDatosUsuario(
            WebElement fila, String nombre, String email, String edad, String genero) {
        List<WebElement> celdas = fila.findElements(By.cssSelector("td"));
        assertEquals(nombre, celdas.get(0).getText());
        assertEquals(email, celdas.get(1).getText());
        assertEquals(edad, celdas.get(2).getText());
        assertEquals(genero, celdas.get(3).getText());
    }

    private String nuevoEmail() {
        String identificador = UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        return "e2e-" + identificador + "@example.com";
    }

    private void limpiarUsuarioDePrueba() {
        if (emailDePrueba == null) {
            return;
        }

        List<WebElement> modales = driver.findElements(ACTIVE_MODAL);
        if (!modales.isEmpty()) {
            List<WebElement> botonesCerrar = modales.get(0).findElements(By.cssSelector(".close.icon"));
            if (!botonesCerrar.isEmpty()) {
                botonesCerrar.get(0).click();
            } else if (modales.get(0).getText().contains("Delete User")) {
                modales.get(0).findElement(By.xpath(".//button[normalize-space()='Yes']")).click();
            }
        }

        List<WebElement> filas = driver.findElements(filaPorEmail(emailDePrueba));
        if (!filas.isEmpty()) {
            filas.get(0).findElement(By.xpath(".//button[normalize-space()='Delete']")).click();
            WebElement confirmacion = wait.until(
                    ExpectedConditions.visibilityOfElementLocated(ACTIVE_MODAL));
            confirmacion.findElement(By.xpath(".//button[normalize-space()='Yes']")).click();
            wait.until(ExpectedConditions.numberOfElementsToBe(
                    filaPorEmail(emailDePrueba), 0));
        }
    }
}
