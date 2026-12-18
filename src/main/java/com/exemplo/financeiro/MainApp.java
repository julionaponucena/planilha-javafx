package com.exemplo.financeiro;

import com.exemplo.financeiro.controller.PlanilhaController;
import com.exemplo.financeiro.repository.LancamentoRepository;
import com.exemplo.financeiro.repository.MigracaoBanco;
import com.exemplo.financeiro.repository.SqliteLancamentoRepository;
import com.exemplo.financeiro.service.PlanilhaService;
import com.exemplo.financeiro.viewmodel.PlanilhaViewModel;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.image.Image;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Ponto de entrada e composition root. Não conhece os controles da tela:
 * apenas monta repository, serviço e ViewModel e injeta o controller
 * no FXMLLoader.
 */
public class MainApp extends Application {

    @Override
    public void start(Stage palco) throws IOException {
        Path banco = Paths.get(
                System.getProperty("user.home"),
                ".financeiro-javafx",
                "planilha.db");

        Files.createDirectories(banco.getParent());
        new MigracaoBanco(banco).aplicar();

        LancamentoRepository repositorio = new SqliteLancamentoRepository(banco);
        PlanilhaService servico = new PlanilhaService(repositorio);
        PlanilhaViewModel viewModel = new PlanilhaViewModel(servico);

        FXMLLoader carregador = new FXMLLoader(
                getClass().getResource("/com/exemplo/financeiro/planilha-view.fxml")
        );

        carregador.setControllerFactory(classe -> {
            if (classe == PlanilhaController.class) {
                return new PlanilhaController(viewModel);
            }
            try {
                return classe.getDeclaredConstructor().newInstance();
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException("Não foi possível criar o controller.", e);
            }
        });

        Parent raiz = carregador.load();

        Scene cena = new Scene(raiz, 900, 560);
        cena.getStylesheets().add(
                getClass().getResource("/com/exemplo/financeiro/estilo.css").toExternalForm()
        );

        var icone = getClass().getResourceAsStream("/icon.png");
        if (icone != null) {
            palco.getIcons().add(new Image(icone));
        }

        palco.setTitle("Planilha Financeira");
        palco.setScene(cena);
        palco.setMinWidth(720);
        palco.setMinHeight(480);
        palco.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
