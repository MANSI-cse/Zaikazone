const pages = {
  dashboard: ["Overview", "Dashboard"],
  orders: ["Operations", "Orders"],
  menu: ["Catalogue", "Menu"],
  about: ["Project", "About"],
};

document.querySelectorAll(".nav-item").forEach((button) => {
  button.addEventListener("click", () => {
    const page = button.dataset.page;
    document.querySelectorAll(".nav-item").forEach((item) => item.classList.remove("active"));
    document.querySelectorAll(".page").forEach((section) => section.classList.remove("active"));
    button.classList.add("active");
    document.getElementById(page).classList.add("active");
    document.getElementById("eyebrow").textContent = pages[page][0];
    document.getElementById("page-title").textContent = pages[page][1];
  });
});
