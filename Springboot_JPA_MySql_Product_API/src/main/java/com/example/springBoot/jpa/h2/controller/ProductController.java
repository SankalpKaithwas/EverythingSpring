package com.example.springBoot.jpa.h2.controller;

import java.math.BigDecimal;
import java.util.List;

import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.example.springBoot.jpa.h2.docs.BadRequestResponse;
import com.example.springBoot.jpa.h2.docs.CommonErrorResponses;
import com.example.springBoot.jpa.h2.docs.ConflictResponse;
import com.example.springBoot.jpa.h2.docs.ForbiddenResponse;
import com.example.springBoot.jpa.h2.docs.NotFoundResponse;
import com.example.springBoot.jpa.h2.dto.PagedResponse;
import com.example.springBoot.jpa.h2.dto.ProductPatchRequest;
import com.example.springBoot.jpa.h2.dto.ProductRequest;
import com.example.springBoot.jpa.h2.dto.ProductResponse;
import com.example.springBoot.jpa.h2.exceptions.BadRequestException;
import com.example.springBoot.jpa.h2.model.ApiResponse;
import com.example.springBoot.jpa.h2.service.ProductService;

import jakarta.validation.Valid;

@CommonErrorResponses
@RestController // Equivalent to @Controller + @ResponseBody on every method
@RequestMapping(path="/api/products", produces = { MediaType.APPLICATION_JSON_VALUE, MediaType.APPLICATION_XML_VALUE})
public class ProductController {

	/**
	 * Test Using Insomnia.
	 * A complete RESTful CRUD API supporting GET, POST, PUT and DELETE requests.
	 * 
	 * "@ResponseStatus is repeated here only so the OpenAPI docs show the
	 *	success response; keep it equal to the status returned."
	 */
	

	private final ProductService productService;

	public ProductController(ProductService productService) {
		this.productService = productService;
	}

	// GET ALL: http://localhost:8080/api/products
	@GetMapping
	@ResponseStatus(HttpStatus.OK)
	public ResponseEntity<ApiResponse<List<ProductResponse>>> getAll() {
		List<ProductResponse> allProducts = productService.getAllProducts();
		return ResponseEntity.ok(ApiResponse.success("Products fetched successfully", allProducts));
	}	
	
	/** Rule of Thumb: If the client passes Accept: application/json, Spring responds with JSON. 
	 * If the client passes Accept: application/xml, Spring responds with XML. If no Accept
	 * header is specified, Spring defaults to JSON.
	 * Strictly expects XML in request, strictly sends XML in response,
		If you leave @PostMapping without consumes/produces, the endpoint becomes 
		format-agnostic: it accepts both JSON and XML based on the client's headers.
	 */
		
	// POST (Create): http://localhost:8080/api/products
	@PostMapping(consumes = { MediaType.APPLICATION_JSON_VALUE, MediaType.APPLICATION_XML_VALUE })
	@ResponseStatus(HttpStatus.CREATED)
	@ConflictResponse @ForbiddenResponse @BadRequestResponse
	public ResponseEntity<ApiResponse<ProductResponse>> 
				createProduct(@Valid @RequestBody ProductRequest product) {
		ProductResponse saved = productService.addProduct(product);
		return ResponseEntity.status(HttpStatus.CREATED).
				body(ApiResponse.success("Product Created Successfully", saved));
	}
	
	// GET by ID : http://localhost:8080/api/products/1
	@GetMapping("/{id}")
	@ResponseStatus(HttpStatus.OK)
	@NotFoundResponse @BadRequestResponse
	public ResponseEntity<ApiResponse<ProductResponse>> getById(@PathVariable Long id) {
		ProductResponse product = productService.getProductById(id);
		return ResponseEntity.ok(ApiResponse.success("Products fetched successfully", product));
	}
	
	//With PUT, you must fetch the existing resource first, update the one
	//value locally, and send back the entire representation (all tags/fields).
	// PUT (Update): http://localhost:8080/api/products/1
	@PutMapping(path = "/{id}", consumes = { MediaType.APPLICATION_JSON_VALUE, MediaType.APPLICATION_XML_VALUE })
	@ResponseStatus(HttpStatus.OK)
	@ConflictResponse @ForbiddenResponse @NotFoundResponse @BadRequestResponse
	public ResponseEntity<ApiResponse<ProductResponse>> updateProduct(@PathVariable Long id,
			@Valid @RequestBody ProductRequest productRequest) {
		ProductResponse updated = productService.updateProduct(id, productRequest);
		return ResponseEntity.ok(ApiResponse.success("Updated Successfully", updated));
	}

	// DELETE : http://localhost:8080/api/products/1
	@DeleteMapping("/{id}")
	@ResponseStatus(HttpStatus.OK)
	@ForbiddenResponse @NotFoundResponse @BadRequestResponse
	public ResponseEntity<ApiResponse<Void>> deleteProduct(@PathVariable Long id) {
		productService.deleteProduct(id);
//		return ResponseEntity.status(HttpStatus.NO_CONTENT).build();
		/** Above code is standard way to return the response of a DELETE call. */
		// Just return body with some value for audit or for undo, use below - 
		return ResponseEntity.ok(ApiResponse.success("Product Deleted Successfully",null));
	}
	
	/** Adding CUSTOM Query Endpoints - */
	
	// Search endpoint: http://localhost:8080/api/products/search?productName=mouse
    @GetMapping("/search")
    @ResponseStatus(HttpStatus.OK)
    @BadRequestResponse
	public ResponseEntity<ApiResponse<List<ProductResponse>>> 
    			searchProductsByName(@RequestParam String productName) {
		if(productName.isBlank()) {
			throw new BadRequestException("Product Name cannot be blank."
					+ " Please try again by Providing a Product Name.");
		}
    	List<ProductResponse> product = productService.searchByNameIgnoreCase(productName);
		if (!product.isEmpty()) {
			return ResponseEntity
					.ok(ApiResponse.success(String.format(
							"Found Product(s) matching '%s'", productName), product));
		} else {
			return ResponseEntity.ok(
					ApiResponse.success(String.format(
							"No Product(s) Found matching keyword '%s'", productName), product));
		}
	}
	
    // Filter by max price: http://localhost:8080/api/products/filter?maxPrice=50.0
    @GetMapping("/filter")
    @ResponseStatus(HttpStatus.OK)
    @BadRequestResponse
    public ResponseEntity<ApiResponse<List<ProductResponse>>> 
    		filterByMaxPrice(@RequestParam BigDecimal maxPrice) {
         List<ProductResponse> filterByMaxPrice = productService.filterByMaxPrice(maxPrice);
         return ResponseEntity.ok(ApiResponse.success(
        		 "List of products within 'Max Price' Range",filterByMaxPrice));
    }

    // Price range filter: http://localhost:8080/api/products/range?min=20&max=100
    @GetMapping("/range")
    @ResponseStatus(HttpStatus.OK)
    @BadRequestResponse
    public ResponseEntity<ApiResponse<List<ProductResponse>>> 
    		filterByRange(@RequestParam BigDecimal min, @RequestParam BigDecimal max) {
        return ResponseEntity.ok(ApiResponse.success(
        		"Fetched products within the limit " + min +" and " + max,
        		productService.filterByPriceRange(min, max)));
    }
	
	/** Spring MVC has built-in support for Pageable. When you include Pageable pageable as a method argument,
	 *  Spring automatically parses ?page=, ?size=, and ?sort= from the request URL. 
	 *  @PageableDefault: Sets the defaults if the client doesn't pass query parameters.
		Zero-indexed: In Spring Data, pages start at index 0 (Page 0 = first page).*/
    
	// URL: http://localhost:8080/api/products/paged?page=0&size=3&sort=price,desc
	@GetMapping("/paged")
	@ResponseStatus(HttpStatus.OK)
	 @BadRequestResponse
	public ResponseEntity<ApiResponse<PagedResponse<ProductResponse>>> 
			getProductsPaged(@PageableDefault(page = 0, size = 5, sort = "id") @ParameterObject
					Pageable pageable) {
	
		Page<ProductResponse> page = productService.getProductsPaginated(pageable);
	    return ResponseEntity.ok(ApiResponse.success(PagedResponse.from(page)));
	}	
	/**
	 * @ParameterObject tells springdoc: "this object's fields are query parameters,
	 *                  list them one by one" instead of one object-valued
	 *                  parameter. It affects only the documentation. The controller
	 *                  behavior is unchanged.
	 */
	
	@PatchMapping(path = "/{id}", 
			consumes = { MediaType.APPLICATION_JSON_VALUE, MediaType.APPLICATION_XML_VALUE })
	@ResponseStatus(HttpStatus.OK)
	@ConflictResponse  @ForbiddenResponse @NotFoundResponse @BadRequestResponse
	public ResponseEntity<ApiResponse<ProductResponse>> patchProduct(@PathVariable Long id,
			@Valid @RequestBody ProductPatchRequest patchRequest) {
		ProductResponse updated = productService.patchProduct(id, patchRequest);
		return ResponseEntity.ok(ApiResponse.success("Product partially updated successfully", updated));
	}
}
