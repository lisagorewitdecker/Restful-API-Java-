const loginPanel = document.querySelector("#login-panel");
const productsPanel = document.querySelector("#products-panel");
const loginForm = document.querySelector("#login-form");
const productForm = document.querySelector("#product-form");
const productName = document.querySelector("#product-name");
const productPrice = document.querySelector("#product-price");
const productsTableBody = document.querySelector("#products-table-body");
const emptyProducts = document.querySelector("#empty-products");
const statusMessage = document.querySelector("#status-message");
const logoutButton = document.querySelector("#logout-button");
const refreshButton = document.querySelector("#refresh-button");
const saveProductButton = document.querySelector("#save-product-button");
const cancelEditButton = document.querySelector("#cancel-edit-button");

let editingProductId = null;

loginForm.addEventListener("submit", async (event) => {
    event.preventDefault();
    clearStatus();
    const formData = new FormData(loginForm);

    try {
        const response = await fetch("/api/auth/login", {
            method: "POST",
            headers: {
                "Content-Type": "application/json",
                "Accept": "application/json",
                "X-Requested-With": "XMLHttpRequest"
            },
            body: JSON.stringify({
                username: formData.get("username"),
                password: formData.get("password")
            })
        });
        if (!response.ok) {
            throw new Error(response.status === 401 ? "That username or password was not accepted." : await errorMessage(response));
        }

        const token = await response.json();
        sessionStorage.setItem("product-api-token", token.accessToken);
        loginForm.reset();
        await showProducts();
    } catch (error) {
        showStatus(error.message, true);
    }
});

productForm.addEventListener("submit", async (event) => {
    event.preventDefault();
    clearStatus();
    const product = {
        name: productName.value.trim(),
        price: Number(productPrice.value)
    };
    const isEditing = editingProductId !== null;

    try {
        await apiRequest(isEditing ? `/api/products/${editingProductId}` : "/api/products", {
            method: isEditing ? "PUT" : "POST",
            body: JSON.stringify(product)
        });
        resetProductForm();
        showStatus(isEditing ? "Product updated." : "Product added.");
        await loadProducts();
    } catch (error) {
        showStatus(error.message, true);
    }
});

refreshButton.addEventListener("click", loadProducts);
cancelEditButton.addEventListener("click", resetProductForm);
logoutButton.addEventListener("click", () => {
    sessionStorage.removeItem("product-api-token");
    productsPanel.classList.add("hidden");
    logoutButton.classList.add("hidden");
    loginPanel.classList.remove("hidden");
    resetProductForm();
    clearStatus();
    document.querySelector("#username").focus();
});

async function showProducts() {
    loginPanel.classList.add("hidden");
    productsPanel.classList.remove("hidden");
    logoutButton.classList.remove("hidden");
    try {
        await loadProducts();
    } catch (error) {
        showStatus(error.message, true);
    }
}

async function loadProducts() {
    clearStatus();
    try {
        const products = await apiRequest("/api/products");
        renderProducts(products);
    } catch (error) {
        showStatus(error.message, true);
    }
}

async function apiRequest(url, options = {}) {
    const headers = {
        "Accept": "application/json",
        "X-Requested-With": "XMLHttpRequest",
        "Authorization": `Bearer ${sessionStorage.getItem("product-api-token")}`,
        ...options.headers
    };
    if (options.body) {
        headers["Content-Type"] = "application/json";
    }

    const response = await fetch(url, { ...options, headers });
    if (response.status === 401) {
        sessionStorage.removeItem("product-api-token");
        productsPanel.classList.add("hidden");
        logoutButton.classList.add("hidden");
        loginPanel.classList.remove("hidden");
        resetProductForm();
        throw new Error("Your sign-in expired. Please sign in again.");
    }
    if (!response.ok) {
        throw new Error(await errorMessage(response));
    }
    if (response.status === 204) {
        return null;
    }
    return response.json();
}

async function errorMessage(response) {
    if (response.status === 503) {
        return "The database is temporarily unavailable. Please try again shortly.";
    }
    try {
        const body = await response.json();
        return body.detail || body.message || body.error || `Request failed (${response.status}).`;
    } catch {
        return `Request failed (${response.status}).`;
    }
}

function renderProducts(products) {
    productsTableBody.replaceChildren();
    emptyProducts.classList.toggle("hidden", products.length !== 0);

    for (const product of products) {
        const row = document.createElement("tr");
        addCell(row, product.id);
        addCell(row, product.name);
        addCell(row, Number(product.price).toFixed(2));

        const actions = document.createElement("td");
        actions.className = "row-actions";
        const editButton = actionButton("Edit", "button-secondary");
        editButton.addEventListener("click", () => beginEdit(product));
        const deleteButton = actionButton("Delete", "button-danger");
        deleteButton.addEventListener("click", () => deleteProduct(product.id));
        actions.append(editButton, deleteButton);
        row.append(actions);
        productsTableBody.append(row);
    }
}

function addCell(row, value) {
    const cell = document.createElement("td");
    cell.textContent = value;
    row.append(cell);
}

function actionButton(label, styleClass) {
    const button = document.createElement("button");
    button.type = "button";
    button.className = `button button-small ${styleClass}`;
    button.textContent = label;
    return button;
}

function beginEdit(product) {
    editingProductId = product.id;
    productName.value = product.name;
    productPrice.value = product.price;
    document.querySelector("#product-form-heading").textContent = `Edit product #${product.id}`;
    saveProductButton.textContent = "Save changes";
    cancelEditButton.classList.remove("hidden");
    productName.focus();
}

async function deleteProduct(id) {
    if (!window.confirm(`Delete product #${id}?`)) {
        return;
    }
    clearStatus();
    try {
        await apiRequest(`/api/products/${id}`, { method: "DELETE" });
        if (editingProductId === id) {
            resetProductForm();
        }
        showStatus("Product deleted.");
        await loadProducts();
    } catch (error) {
        showStatus(error.message, true);
    }
}

function resetProductForm() {
    editingProductId = null;
    productForm.reset();
    document.querySelector("#product-form-heading").textContent = "Add a product";
    saveProductButton.textContent = "Add product";
    cancelEditButton.classList.add("hidden");
}

function showStatus(message, isError = false) {
    statusMessage.textContent = message;
    statusMessage.classList.toggle("error-message", isError);
    statusMessage.classList.remove("hidden");
}

function clearStatus() {
    statusMessage.textContent = "";
    statusMessage.classList.add("hidden");
    statusMessage.classList.remove("error-message");
}

if (sessionStorage.getItem("product-api-token")) {
    showProducts();
}