//src/main/java/module-info.java
module com.alex.andreiev.bn.gridbot {
    requires javafx.controls;
    requires javafx.fxml;
    requires lombok;
    requires org.apache.logging.log4j;
    requires com.fasterxml.jackson.databind;
    requires java.net.http;
    requires com.google.common;
    requires jakarta.persistence;
    requires org.hibernate.orm.core;
    requires java.naming;
    requires com.fasterxml.jackson.datatype.jsr310;
    requires io.reactivex.rxjava3;
    requires org.mapstruct;
    requires com.fasterxml.jackson.core;
    requires java.desktop;

    exports com.alex.andreiev.bn.gridbot;
    exports com.alex.andreiev.bn.gridbot.controller;
    exports modules;
    exports com.alex.andreiev.bn.gridbot.service;
    exports com.alex.andreiev.bn.gridbot.worker;

    opens com.alex.andreiev.bn.gridbot;
    opens com.alex.andreiev.bn.gridbot.controller to javafx.fxml;
    opens com.alex.andreiev.bn.gridbot.polymarket to com.fasterxml.jackson.databind;
    opens modules;
    exports com.alex.andreiev.bn.gridbot.core;
    exports com.alex.andreiev.bn.gridbot.polymarket to com.fasterxml.jackson.databind;
}