package com.polynomial;

import java.util.ArrayList;
import java.util.List;

public class PolynomeSecondDegre {
    int a, b, c;

    public PolynomeSecondDegre(int a, int b, int c){
        this.a = a;
        this.b = b;
        this.c = c;
    }

    public double delta(){
        return b * b - 4 * a * c;
    }

    public List<Double> findTheRoots(){
        List<Double> roots = new ArrayList<>();

        if(delta() > 0){
            double root1 = (- b - Math.sqrt(delta())) / 2.0 * a;
            double root2 = (- b + Math.sqrt(delta())) / 2.0 * a;
            roots.add(root1);
            roots.add(root2);
        } else if (delta() == 0){
            double root3 = (-b) /  2.0 * a;
            roots.add(root3);
        }

        return roots;
    }

}
