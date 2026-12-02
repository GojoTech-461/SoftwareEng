/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/UnitTests/JUnit4TestClass.java to edit this template
 */

package com.bva;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.fail;

import com.bva.TemperatureRegulator.Action;

/**
 *
 * @author Mouha
 */
public class TemperatureRegulatorTest {

    public TemperatureRegulatorTest() {
    }

    /**
     * Test of compute method, of class TemperatureRegulator.
     */
    @org.junit.Test
    public void testCompute() {
        System.out.println("compute");
        double current = 32.0;
        double target = 32.5;
        TemperatureRegulator instance = new TemperatureRegulator();
        TemperatureRegulator.Action expResult = Action.STANDBY;
        TemperatureRegulator.Action result = instance.compute(current, target);
        assertEquals(expResult, result);
        // TODO review the generated test code and remove the default call to fail.
        fail("The test case is a prototype.");
    }

}