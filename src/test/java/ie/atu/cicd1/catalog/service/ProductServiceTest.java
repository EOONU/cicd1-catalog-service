package ie.atu.cicd1.catalog.service;

import ie.atu.cicd1.catalog.dto.CreateProductRequest;
import ie.atu.cicd1.catalog.model.Category;
import ie.atu.cicd1.catalog.model.Product;
import ie.atu.cicd1.catalog.repository.CategoryRepository;
import ie.atu.cicd1.catalog.repository.ProductRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

    @Mock
    private ProductRepository repository;

    @Mock
    private CategoryRepository categoryRepository;

    @InjectMocks
    private ProductService productService;

    @Test
    void returnsProductsAboveMinimumPrice() {
        BigDecimal price = new BigDecimal("100");
        Product laptop = new Product();
        laptop.setName("Laptop");
        laptop.setPrice(new BigDecimal("799.99"));
        when(repository.findByMinimumPrice(price)).thenReturn(List.of(laptop));

        List<Product> result = productService.getByMinimumPrice(price);

        assertEquals(1, result.size());
        assertEquals("Laptop", result.getFirst().getName());
        assertEquals(new BigDecimal("799.99"), result.getFirst().getPrice());
        verify(repository).findByMinimumPrice(price);
        verifyNoInteractions(categoryRepository);
    }

    @Test
    void returnsEmptyListWhenNoProductsQualify() {
        BigDecimal price = new BigDecimal("5000");
        when(repository.findByMinimumPrice(price)).thenReturn(List.of());

        List<Product> result = productService.getByMinimumPrice(price);

        assertTrue(result.isEmpty());
        verify(repository).findByMinimumPrice(price);
        verifyNoInteractions(categoryRepository);
    }

    @Test
    void createsProductWithExistingCategory() {
        Category category = new Category(2L, "Accessories");
        CreateProductRequest request = new CreateProductRequest(
                "Keyboard", new BigDecimal("79.99"), 2L);
        when(categoryRepository.findById(2L)).thenReturn(Optional.of(category));
        when(repository.save(any(Product.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Product result = productService.createProduct(request);

        assertEquals("Keyboard", result.getName());
        assertEquals(new BigDecimal("79.99"), result.getPrice());
        assertSame(category, result.getCategory());
        verify(categoryRepository).findById(2L);
        verify(repository).save(result);
    }

    @Test
    void rejectsUnknownCategory() {
        CreateProductRequest request = new CreateProductRequest(
                "Keyboard", new BigDecimal("79.99"), 999999L);
        when(categoryRepository.findById(999999L)).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class, () -> productService.createProduct(request));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        verify(categoryRepository).findById(999999L);
        verify(repository, never()).save(any(Product.class));
    }

    @Test
    void rejectsMissingCategoryId() {
        CreateProductRequest request = new CreateProductRequest(
                "Keyboard", new BigDecimal("79.99"), null);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class, () -> productService.createProduct(request));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        assertEquals("categoryId is required", exception.getReason());
        verifyNoInteractions(repository, categoryRepository);
    }
}
