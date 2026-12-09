package app;

import app.controllers.ShoppingListController;
import app.dao.SecurityDAO;
import app.dao.ShoppingListDAOImpl;
import app.dao.UserDAOImpl;
import app.dto.RegisterDTO;
import app.exceptions.APIException;
import app.routes.Routes;
import app.security.SecurityController;
import app.api.APIReader;
import app.config.ApplicationConfig;
import app.controllers.FoodWasteController;
import app.services.SallingService;
import app.utils.Utils;
import io.javalin.Javalin;

public class Main {
    public static void main(String[] args) {
        /*
         * using ternery operator can we ask if the server has been Deployed and then
         * access
         * the api via System.getenv().
         * otherwise we access the api by the local value, Utils.getPropertyValue(),
         * which is what we do. as this is a test api from sallinggroup.
         */
        String FWAPIKEY = getConfig("FWAPI_KEY");

        String CAPIKEY = getConfig("CAPI_KEY");

        APIReader apiReader = new APIReader();
        SallingService foodWasteService = new SallingService(FWAPIKEY, apiReader);
        FoodWasteController foodWasteController = new FoodWasteController(foodWasteService);
        ShoppingListController shoppingListController = new ShoppingListController(new ShoppingListDAOImpl(), new UserDAOImpl());

        SecurityDAO securityDAO = new SecurityDAO();
        createAdminIfMissing(securityDAO);
        SecurityController securityController = new SecurityController(new SecurityDAO());

        Routes routes = new Routes(foodWasteController, shoppingListController, securityController);

        Javalin app = ApplicationConfig.createServer(routes.getRoutes(), securityController);
        app.start(8000);
    }

    // Creates the admin account on startup. Only the first time - after that it already exists
    private static void createAdminIfMissing(SecurityDAO securityDAO){
        String adminEmail = getConfig("ADMIN_EMAIL");
        String adminPassword = getConfig("ADMIN_PASSWORD");

        securityDAO.createRole("ADMIN");
        try{
            securityDAO.createUser(new RegisterDTO("admin", adminPassword, "Admin", "Admin", adminEmail, null, null));
        } catch (APIException e){
            if(e.getCode() != 409) throw e;
        }
        securityDAO.addUserRole("admin", "ADMIN");
    }

    private static String getConfig(String key){
        return System.getenv("DEPLOYED") != null 
            ? System.getenv(key)
            : Utils.getPropertyValue(key, "config.properties");
    }
}