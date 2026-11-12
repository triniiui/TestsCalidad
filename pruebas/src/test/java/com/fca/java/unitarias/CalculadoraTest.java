package com.fca.java.unitarias;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

public class CalculadoraTest {

    private Calculadora calculadora;

    @BeforeEach
    public void setUp() {
        calculadora = new Calculadora();
    }

    // ==========================================
    // PRUEBAS UNITARIAS: SUMA
    // ==========================================

    @ParameterizedTest(name = "Caso {index}: {0} + {1} = {2}")
    @DisplayName("Suma: Números positivos parametrizados")
    @CsvSource({
            "5.0, 3.0, 8.0",
            "10.0, 20.0, 30.0",
            "1.5, 2.5, 4.0",
            "100.0, 250.0, 350.0",
            "0.1, 0.2, 0.3"
    })
    public void testSumaPositivos(double operador1, double operador2, double esperado) {
        double resultado = calculadora.suma(operador1, operador2);
        assertThat(resultado)
                .as("%s + %s debe ser %s", operador1, operador2, esperado)
                .isCloseTo(esperado, within(0.0001));
    }

    @Test
    @DisplayName("Suma: Dos números negativos")
    public void testSumaNegativos() {
        double resultado = calculadora.suma(-4.0, -6.0);
        assertThat(resultado)
                .as("(-4.0) + (-6.0) debe ser -10.0")
                .isCloseTo(-10.0, within(0.0001));
    }

    @Test
    @DisplayName("Suma: Un número positivo y un negativo")
    public void testSumaPositivoYNegativo() {
        double resultado = calculadora.suma(10.0, -4.0);
        assertThat(resultado)
                .as("10.0 + (-4.0) debe ser 6.0")
                .isCloseTo(6.0, within(0.0001));
    }

    @Test
    @DisplayName("Suma: Elemento neutro (cero)")
    public void testSumaConCero() {
        assertThat(calculadora.suma(7.5, 0.0))
                .as("7.5 + 0.0 debe ser 7.5")
                .isCloseTo(7.5, within(0.0001));

        assertThat(calculadora.suma(0.0, 0.0))
                .as("0.0 + 0.0 debe ser 0.0")
                .isZero();
    }

    @Test
    @DisplayName("Suma: Números con decimales")
    public void testSumaDecimales() {
        double resultado = calculadora.suma(2.25, 3.75);
        assertThat(resultado)
                .as("2.25 + 3.75 debe ser 6.0")
                .isCloseTo(6.0, within(0.0001));
    }

    // ==========================================
    // PRUEBAS UNITARIAS: RESTA
    // ==========================================

    @Test
    @DisplayName("Resta: Dos números positivos con resultado positivo")
    public void testRestaPositivosResultadoPositivo() {
        double resultado = calculadora.resta(10.0, 4.0);
        assertThat(resultado)
                .as("10.0 - 4.0 debe ser 6.0")
                .isCloseTo(6.0, within(0.0001));
    }

    @Test
    @DisplayName("Resta: Dos números positivos con resultado negativo")
    public void testRestaPositivosResultadoNegativo() {
        double resultado = calculadora.resta(3.0, 8.0);
        assertThat(resultado)
                .as("3.0 - 8.0 debe ser -5.0")
                .isCloseTo(-5.0, within(0.0001));
    }

    @Test
    @DisplayName("Resta: Operaciones con números negativos")
    public void testRestaConNegativos() {
        assertThat(calculadora.resta(-5.0, -3.0))
                .as("(-5.0) - (-3.0) debe ser -2.0")
                .isCloseTo(-2.0, within(0.0001));

        assertThat(calculadora.resta(5.0, -2.0))
                .as("5.0 - (-2.0) debe ser 7.0")
                .isCloseTo(7.0, within(0.0001));
    }

    @Test
    @DisplayName("Resta: Elemento neutro (cero)")
    public void testRestaConCero() {
        assertThat(calculadora.resta(8.5, 0.0))
                .as("8.5 - 0.0 debe ser 8.5")
                .isCloseTo(8.5, within(0.0001));

        assertThat(calculadora.resta(0.0, 5.0))
                .as("0.0 - 5.0 debe ser -5.0")
                .isCloseTo(-5.0, within(0.0001));
    }

    @Test
    @DisplayName("Resta: Números con decimales")
    public void testRestaDecimales() {
        double resultado = calculadora.resta(5.75, 2.25);
        assertThat(resultado)
                .as("5.75 - 2.25 debe ser 3.5")
                .isCloseTo(3.5, within(0.0001));
    }

    // ==========================================
    // PRUEBAS UNITARIAS: MULTIPLICACIÓN
    // ==========================================

    @Test
    @DisplayName("Multiplicación: Dos números positivos")
    public void testMultiplicaPositivos() {
        double resultado = calculadora.multiplica(4.0, 2.5);
        assertThat(resultado)
                .as("4.0 * 2.5 debe ser 10.0")
                .isCloseTo(10.0, within(0.0001));
    }

    @Test
    @DisplayName("Multiplicación: Dos números negativos")
    public void testMultiplicaNegativos() {
        double resultado = calculadora.multiplica(-3.0, -4.0);
        assertThat(resultado)
                .as("(-3.0) * (-4.0) debe ser 12.0")
                .isCloseTo(12.0, within(0.0001));
    }

    @Test
    @DisplayName("Multiplicación: Positivo por negativo")
    public void testMultiplicaPositivoYNegativo() {
        double resultado = calculadora.multiplica(5.0, -3.0);
        assertThat(resultado)
                .as("5.0 * (-3.0) debe ser -15.0")
                .isCloseTo(-15.0, within(0.0001));
    }

    @Test
    @DisplayName("Multiplicación: Elemento absorbente (cero)")
    public void testMultiplicaPorCero() {
        assertThat(calculadora.multiplica(10.0, 0.0))
                .as("10.0 * 0.0 debe ser 0.0")
                .isZero();

        assertThat(calculadora.multiplica(0.0, 7.0))
                .as("0.0 * 7.0 debe ser 0.0")
                .isZero();
    }

    @Test
    @DisplayName("Multiplicación: Elemento neutro (uno)")
    public void testMultiplicaPorUno() {
        double resultado = calculadora.multiplica(9.5, 1.0);
        assertThat(resultado)
                .as("9.5 * 1.0 debe ser 9.5")
                .isCloseTo(9.5, within(0.0001));
    }

    @Test
    @DisplayName("Multiplicación: Números decimales")
    public void testMultiplicaDecimales() {
        double resultado = calculadora.multiplica(2.5, 0.5);
        assertThat(resultado)
                .as("2.5 * 0.5 debe ser 1.25")
                .isCloseTo(1.25, within(0.0001));
    }

    // ==========================================
    // PRUEBAS UNITARIAS: DIVISIÓN
    // ==========================================

    @Test
    @DisplayName("División: División exacta de enteros como double")
    public void testDivideExacta() {
        double resultado = calculadora.divide(9.0, 3.0);
        assertThat(resultado)
                .as("9.0 / 3.0 debe ser 3.0")
                .isCloseTo(3.0, within(0.0001));
    }

    @Test
    @DisplayName("División: Resultado decimal")
    public void testDivideConResultadoDecimal() {
        double resultado = calculadora.divide(5.0, 2.0);
        assertThat(resultado)
                .as("5.0 / 2.0 debe ser 2.5")
                .isCloseTo(2.5, within(0.0001));
    }

    @Test
    @DisplayName("División: Números negativos")
    public void testDivideConNegativos() {
        assertThat(calculadora.divide(-15.0, 3.0))
                .as("(-15.0) / 3.0 debe ser -5.0")
                .isCloseTo(-5.0, within(0.0001));

        assertThat(calculadora.divide(-20.0, -4.0))
                .as("(-20.0) / (-4.0) debe ser 5.0")
                .isCloseTo(5.0, within(0.0001));
    }

    @Test
    @DisplayName("División: Dividir cero entre cualquier número")
    public void testDivideCeroEntreNumero() {
        double resultado = calculadora.divide(0.0, 5.0);
        assertThat(resultado)
                .as("0.0 / 5.0 debe ser 0.0")
                .isZero();
    }

    @Test
    @DisplayName("División: Dividir entre cero en punto flotante genera infinito")
    public void testDivideEntreCero() {
        double resultado = calculadora.divide(5.0, 0.0);
        assertThat(resultado)
                .as("Dividir un double entre 0.0 debe dar infinito positivo")
                .isInfinite()
                .isEqualTo(Double.POSITIVE_INFINITY);
    }
}
