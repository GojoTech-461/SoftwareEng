package com.tp_calculator;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.api.Test;

public class CalculatorTest {
    @Test
    void add_twoPositivenumbers_shouldReturnSum() {
        Calculator calc = new Calculator();

        int result = calc.add(2, 3);

        assertEquals(5, result, "2 + 3 should equal 5");
    }

    @Test
    void testSubstract() {
        Calculator calc = new Calculator();

        int result = calc.substract(2, 3);

        assertEquals(-1, result, "2 - 3 should equal -1");
        
    }

    @Test
    void testMultiply() {
        Calculator calc = new Calculator();

        int result = calc.multiply(2, 3);

        assertEquals(6, result, "2 * 3 should equal 6");
    }

    @Test
    void testDivide() {
        Calculator calc = new Calculator();
        ArithmeticException ex = assertThrows(ArithmeticException.class, () -> calc.divide(10, 0));
        assertEquals("/ by zero", ex.getMessage());
       
    }
}
