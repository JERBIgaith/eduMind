module org.example.edumind_ai {
    requires javafx.controls;
    requires javafx.fxml;
    requires javafx.swing;
    requires java.net.http;
    requires java.sql;
    requires org.json;
    requires org.apache.pdfbox;
    requires org.jfree.jfreechart;

    opens org.example.edumind_ai to javafx.fxml;
    opens org.example.edumind_ai.ui to javafx.fxml;

    exports org.example.edumind_ai;
    exports org.example.edumind_ai.ui;
    exports org.example.edumind_ai.ai;
    exports org.example.edumind_ai.data;
    exports org.example.edumind_ai.utils;
}
