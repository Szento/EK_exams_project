package app.routes;

import app.controllers.FoodWasteController;
import app.controllers.ShoppingListController;
import app.security.AccessRole;
import app.security.SecurityController;
import io.javalin.apibuilder.EndpointGroup;

import static io.javalin.apibuilder.ApiBuilder.*;


public class Routes {
    private final FoodWasteController foodWasteController;
    private final ShoppingListController shoppingListController;
    private final SecurityController securityController;

    public Routes(FoodWasteController foodWasteController, ShoppingListController shoppingListController, SecurityController securityController) {
        this.foodWasteController = foodWasteController;
        this.shoppingListController = shoppingListController;
        this.securityController = securityController;
    }

    public EndpointGroup getRoutes() {
        return () -> {
            get("/food-waste/{zip}", foodWasteController::getByZip, AccessRole.ANYONE);
            get("/", ctx -> ctx.result("Shopping list API"), AccessRole.ANYONE);

            path("auth", () -> {
                post("register", securityController::register, AccessRole.ANYONE);
                post("login", securityController::login, AccessRole.ANYONE);
                get("me", securityController::me, AccessRole.USER, AccessRole.ADMIN);
            });

            path("shoppinglists", () -> {
                get(shoppingListController::getAll, AccessRole.USER, AccessRole.ADMIN);
                get("{id}", shoppingListController::getById, AccessRole.USER, AccessRole.ADMIN);
                post(shoppingListController::create, AccessRole.USER, AccessRole.ADMIN);
                put("{id}", shoppingListController::update, AccessRole.USER, AccessRole.ADMIN);
                delete("{id}", shoppingListController::delete, AccessRole.USER, AccessRole.ADMIN);
            });
        };

    }


}
