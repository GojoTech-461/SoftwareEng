/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/UnitTests/JUnit4TestClass.java to edit this template
 */

package com.polynomial;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.fail;
import org.junit.Test;

/**
 *
 * @author Mouha
 */
public class PolynomeSecondDegreTest {

    public PolynomeSecondDegreTest() {
    }

    /**
     * Test of delta method, of class PolynomeSecondDegre.
     */
    @Test
    public void testDelta() {
        System.out.println("delta");
        PolynomeSecondDegre instance = new PolynomeSecondDegre(1, -5, 6);
        double expResult = 1;
        double result = instance.delta();
        assertEquals(expResult, result, 0);
        // TODO review the generated test code and remove the default call to fail.
        fail("The test case is a prototype.");
    }

    /**
     * Test of findTheRoots method, of class PolynomeSecondDegre.
     */
    @Test
    public void testFindTheRoots() {
        System.out.println("findTheRoots");
        PolynomeSecondDegre instance = new PolynomeSecondDegre(1, -5, 6);
        List<Double> expResult = new ArrayList<>(List.of(2.0, 3.0));
        List<Double> result = instance.findTheRoots();
        assertEquals(expResult, result);
        // TODO review the generated test code and remove the default call to fail.
        fail("The test case is a prototype.");
    }

}