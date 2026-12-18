package com.franquicias.api.domain;

import com.franquicias.api.domain.exception.ConflictException;
import com.franquicias.api.domain.exception.InvalidDataException;
import com.franquicias.api.domain.exception.NotFoundException;
import com.franquicias.api.domain.model.Branch;
import com.franquicias.api.domain.model.BranchTopProduct;
import com.franquicias.api.domain.model.Franchise;
import com.franquicias.api.domain.model.Product;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class FranchiseTest {

    @Test
    void createTrimsNameAndStartsWithoutBranches() {
        Franchise franchise = Franchise.create("  Burger Co  ");

        assertThat(franchise.id()).isNotBlank();
        assertThat(franchise.name()).isEqualTo("Burger Co");
        assertThat(franchise.branches()).isEmpty();
    }

    @Test
    void rejectsBlankNames() {
        assertThatThrownBy(() -> Franchise.create(" ")).isInstanceOf(InvalidDataException.class);
        assertThatThrownBy(() -> Branch.create(null)).isInstanceOf(InvalidDataException.class);
        assertThatThrownBy(() -> Product.create("", 1)).isInstanceOf(InvalidDataException.class);
    }

    @Test
    void rejectsNegativeOrMissingStock() {
        assertThatThrownBy(() -> Product.create("Papas", -1)).isInstanceOf(InvalidDataException.class);
        assertThatThrownBy(() -> Product.create("Papas", null)).isInstanceOf(InvalidDataException.class);
        assertThatThrownBy(() -> Product.create("Papas", 1).withStock(-5)).isInstanceOf(InvalidDataException.class);
    }

    @Test
    void addBranchIsImmutableAndRejectsDuplicatedNames() {
        Franchise original = Franchise.create("Burger Co");
        Franchise updated = original.addBranch(Branch.create("Centro"));

        assertThat(original.branches()).isEmpty();
        assertThat(updated.branches()).extracting(Branch::name).containsExactly("Centro");
        assertThatThrownBy(() -> updated.addBranch(Branch.create("centro")))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void productOperationsOnBranch() {
        Product papas = Product.create("Papas", 10);
        Branch branch = Branch.create("Centro").addProduct(papas).addProduct(Product.create("Gaseosa", 5));

        Branch withStock = branch.updateProduct(papas.id(), p -> p.withStock(30));
        assertThat(withStock.findProduct(papas.id()).stock()).isEqualTo(30);

        Branch renamed = branch.updateProduct(papas.id(), p -> p.withName("Papas grandes"));
        assertThat(renamed.findProduct(papas.id()).name()).isEqualTo("Papas grandes");

        Branch removed = branch.removeProduct(papas.id());
        assertThat(removed.products()).extracting(Product::name).containsExactly("Gaseosa");

        assertThatThrownBy(() -> branch.removeProduct("no-existe")).isInstanceOf(NotFoundException.class);
        assertThatThrownBy(() -> branch.updateProduct(papas.id(), p -> p.withName("GASEOSA")))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void topStockProductByBranchReturnsMaxPerBranchSkippingEmptyOnes() {
        Branch centro = Branch.create("Centro")
                .addProduct(Product.create("Papas", 10))
                .addProduct(Product.create("Gaseosa", 50))
                .addProduct(Product.create("Helado", 50));
        Branch norte = Branch.create("Norte").addProduct(Product.create("Hamburguesa", 7));
        Branch vacia = Branch.create("Vacía");

        Franchise franchise = Franchise.create("Burger Co").addBranch(centro).addBranch(norte).addBranch(vacia);

        List<BranchTopProduct> top = franchise.topStockProductByBranch();

        assertThat(top).extracting(BranchTopProduct::branchName, BranchTopProduct::productName, BranchTopProduct::stock)
                .containsExactly(
                        org.assertj.core.groups.Tuple.tuple("Centro", "Gaseosa", 50),
                        org.assertj.core.groups.Tuple.tuple("Norte", "Hamburguesa", 7));
    }
}
