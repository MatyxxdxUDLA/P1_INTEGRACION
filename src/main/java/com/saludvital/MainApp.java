package com.saludvital;

import com.saludvital.route.PacientesRoute;
import org.apache.camel.main.Main;

public class MainApp {

    public static void main(String[] args) throws Exception {
        Main main = new Main();
        main.configure().addRoutesBuilder(new PacientesRoute());
        main.run(args);
    }
}
