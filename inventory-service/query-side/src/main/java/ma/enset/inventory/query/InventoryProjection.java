package ma.enset.inventory.query;

import java.util.List;
import ma.enset.contracts.InventoryMessages.*;
import org.axonframework.config.ProcessingGroup;
import org.axonframework.eventhandling.EventHandler;
import org.axonframework.queryhandling.QueryHandler;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component @ProcessingGroup("inventory-projection")
public class InventoryProjection {
    private final CategoryRepository categories;
    private final ProductRepository products;
    public InventoryProjection(CategoryRepository categories, ProductRepository products) { this.categories=categories; this.products=products; }
    @EventHandler @Transactional public void on(CategoryCreated e) {
        var c=new CategoryEntity(); c.id=e.id(); c.name=e.name(); c.description=e.description(); categories.save(c);
    }
    @EventHandler @Transactional public void on(ProductSaved e) {
        var p=new ProductEntity(); p.id=e.id(); p.name=e.name(); p.price=e.price(); p.stockQuantity=e.stockQuantity(); p.status=e.status(); p.categoryId=e.categoryId(); products.save(p);
    }
    @EventHandler @Transactional public void on(StockSet e) { var p=products.findById(e.id()).orElseThrow(); p.stockQuantity=e.quantity(); p.status=e.status(); products.save(p); }
    @EventHandler @Transactional public void on(StockReserved e) { changeStock(e.id(),-e.quantity()); }
    @EventHandler @Transactional public void on(StockReleased e) { changeStock(e.id(),e.quantity()); }
    private void changeStock(String id, int delta) {
        var p=products.findById(id).orElseThrow(); p.stockQuantity+=delta;
        if (p.status==ProductStatus.AVAILABLE && p.stockQuantity==0) p.status=ProductStatus.OUT_OF_STOCK;
        else if (p.status==ProductStatus.OUT_OF_STOCK && p.stockQuantity>0) p.status=ProductStatus.AVAILABLE;
        products.save(p);
    }
    @QueryHandler public CategoryList handle(GetCategories q) { return new CategoryList(categories.findAll().stream().map(c -> new CategoryView(c.id,c.name,c.description)).toList()); }
    @QueryHandler public CategoryView handle(GetCategory q) { return categories.findById(q.id()).map(c -> new CategoryView(c.id,c.name,c.description)).orElse(null); }
    @QueryHandler public ProductList handle(GetProducts q) { return new ProductList(products.findAll().stream().map(this::view).toList()); }
    @QueryHandler public ProductView handle(GetProduct q) { return products.findById(q.id()).map(this::view).orElse(null); }
    private ProductView view(ProductEntity p) { return new ProductView(p.id,p.name,p.price,p.stockQuantity,p.status,p.categoryId); }
}
