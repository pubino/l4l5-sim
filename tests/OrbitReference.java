package astro.galaxy;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.event.ActionEvent;
import java.lang.reflect.Field;
import java.util.Random;
import javax.swing.SwingUtilities;

/** Captures initial conditions, paths, and states from the original Java app. */
public final class OrbitReference extends L4L5Canvas {
    @Override
    public void paint(Graphics graphics) {}

    public static void main(String[] args) throws ReflectiveOperationException, InterruptedException {
        Field field = Class.forName("java.lang.Math$RandomNumberGeneratorHolder")
            .getDeclaredField("randomNumberGenerator");
        field.setAccessible(true);
        Random random = (Random) field.get(null);
        SwingUtilities.invokeAndWait(() -> runCases(random));
    }

    private static void runCases(Random random) {
        double[][] cases = {
            {333000, 318, 95.2, 0, 0.0001, 1},
            {1000, 100, 15, 0.45, 0.002, 1},
            {1000, 100, 0, 0.2, 0.0003, 0},
            {1000, 1000, 0, 0.36, 0.025, 1}
        };
        for (int sample = 0; sample < cases.length; sample++) {
            double[] inputs = cases[sample];
            random.setSeed(524);
            L4L5 app = new L4L5();
            app.init();
            OrbitReference model = new OrbitReference();
            app.cc = model;
            app.M0.setText("" + inputs[0]);
            app.M1.setText("" + inputs[1]);
            app.M2.setText("" + inputs[2]);
            app.ECC.setText("" + inputs[3]);
            app.DT.setText("" + inputs[4]);
            app.randwalk = inputs[5] == 1;
            app.actionPerformed(new ActionEvent(app.START, ActionEvent.ACTION_PERFORMED, "Start"));
            model.timer.stop();
            for (int i = 0; i < model.n; i++) {
                for (int j = 0; j < 100; j++) {
                    System.out.println("PATH," + sample + "," + i + "," + j + ","
                        + model.p[i].pathx[j] + "," + model.p[i].pathy[j]);
                }
            }
            int previous = 0;
            int[] checkpoints = sample == 3
                ? new int[]{0, 8246, 8247, 10000}
                : new int[]{0, 1, 500, 9999, 10000, 10001, 20000};
            for (int step : checkpoints) {
                if (step > previous) {
                    model.warp = step - previous;
                    model.actionPerformed(null);
                }
                for (int i = 0; i < model.n; i++) {
                    Body3d body = model.p[i];
                    System.out.println("BODY," + sample + "," + step + "," + i + ","
                        + body.x + "," + body.y + "," + body.vx + "," + body.vy + ","
                        + body.ax + "," + body.ay + "," + body.rad + "," + model.t
                        + "," + (body.col == Color.green));
                }
                previous = step;
            }
        }
    }
}
