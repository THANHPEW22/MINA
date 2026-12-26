const categories = {
  "sp038": "outer",
  "sp037": "outer",
  "sp036": "outer",
  "sp035": "outer",
  "sp034": "outer",
  "sp033": "outer",
  "sp032": "outer",
  "sp031": "outer",
  "sp030": "sets",
  "sp029": "outer",
  "sp028": "tops",
  "sp027": "tops",
  "sp026": "shoes",
  "sp025": "tops",
  "sp024": "outer",
  "sp023": "tops",
  "sp022": "tops",
  "sp021": "tops",
  "sp020": "tops",
  "sp019": "outer",
  "sp018": "outer",
  "sp017": "outer",
  "sp016": "outer",
  "sp015": "outer",
  "sp014": "outer",
  "sp013": "outer",
  "sp012": "outer",
  "sp011": "outer",
  "sp010": "outer",
  "sp009": "outer",
  "sp008": "outer",
  "sp007": "outer",
  "sp006": "outer",
  "polo-hat-scarf": "tops",
  "stussy-down-140": "outer",
  "stone-island-tee": "tops",
  "nike-tech": "sets",
  "tracksuit-colors": "sets",
  "moncler-pink-white": "outer",
  "moncler-collection": "outer",
  "loro-loafer": "shoes",
  "moncler-black": "outer",
  "chrome-hearts": "tops",
  "polo-shirt": "tops",
  "polo-hoodie": "outer",
  "polo-halfzip": "tops",
  "polo-cable": "tops",
  "polo-ami": "tops",
  "polo-knit": "tops",
  "stone-island": "tops",
  "canada-goose": "outer",
  "stussy": "outer"
};

const toolbar = document.querySelector(".catalog-tools");
const search = toolbar.querySelector("input");
const filters = [...toolbar.querySelectorAll("[data-filter]")];
const count = document.querySelector("#result-count");
let category = "all";

const products = [...document.querySelectorAll(".product")].map(card => {
  const image = card.querySelector("img");
  const key = image.getAttribute("src").split("/").pop().replace(/\.jpg$/, "");
  return { card, category: card.dataset.category || categories[key], text: card.textContent.toLowerCase() };
});

function filterProducts() {
  const terms = search.value.trim().toLowerCase().split(/\s+/).filter(Boolean);
  let shown = 0;
  for (const product of products) {
    const matchesCategory = category === "all" || product.category === category;
    product.card.hidden = !matchesCategory || !terms.every((term) => product.text.includes(term));
    if (!product.card.hidden) shown += 1;
  }
  count.textContent = shown + "개";
  document.querySelector("#empty").hidden = shown !== 0;
}

for (const filter of filters) {
  filter.addEventListener("click", () => {
    category = filter.dataset.filter;
    document.querySelectorAll(".category-links a").forEach(link => {
      if (link.dataset.go === category) link.setAttribute("aria-current", "true");
      else link.removeAttribute("aria-current");
    });
    document.querySelector("#catalog-title").textContent = category === "all" ? "전체 상품" : filter.textContent;
    for (const button of filters) button.setAttribute("aria-pressed", String(button === filter));
    filterProducts();
  });
}
search.addEventListener("input", filterProducts);
toolbar.hidden = false;
count.hidden = false;
filterProducts();
document.querySelector("#find").onclick = () => { search.focus({preventScroll:true}); toolbar.scrollIntoView({block:'center'}); };
function choose(group) {
  search.value = "";
  filters.find(f => f.dataset.filter === group).click();
}
document.querySelectorAll("[data-go]").forEach(link => link.onclick = () => choose(link.dataset.go));
document.querySelector("#empty button").onclick = () => choose("all");
const order = document.querySelector("select");
const price = item => parseInt(item.card.querySelector("strong").textContent.replaceAll(",", ""),10);
order.onchange = () => {
  const sorted = products.slice().sort((a,b) => Number(order.value)*(price(a)-price(b)));
  document.querySelector(".product-grid").append(...sorted.map(p=>p.card));
};
const hero = document.querySelector(".hero");
const track = hero.querySelector(".track");
const [prev,next,pause] = hero.querySelectorAll("button");
let current = 0, timer, start;
let paused = matchMedia("(prefers-reduced-motion: reduce)").matches;
function schedule() {
  clearTimeout(timer);
  pause.textContent = paused ? "▶" : "Ⅱ";
  pause.setAttribute("aria-label",paused ? "자동 재생 시작" : "자동 재생 정지");
  if (!paused && !document.hidden && !track.contains(document.activeElement)) timer=setTimeout(()=>move(1),3500);
}
function move(step) {
  current=(current+step+3)%3;
  track.style.transform="translateX("+(-100*current)+"%)";
  [...track.children].forEach((slide,i)=>slide.inert=i!==current);
  schedule();
}
prev.onclick=()=>move(-1);
next.onclick=()=>move(1);
pause.onclick=()=>{paused=!paused;schedule()};
track.onfocusin=schedule;
track.onfocusout=()=>setTimeout(schedule,0);
hero.addEventListener("touchstart",e=>start=e.touches[0],{passive:true});
hero.addEventListener("touchend",e=>{
  if(!start)return;
  const dx=e.changedTouches[0].clientX-start.clientX;
  if(Math.abs(dx)>Math.max(44,Math.abs(e.changedTouches[0].clientY-start.clientY)))move(dx<0?1:-1);
  start=null;
});
document.addEventListener("visibilitychange",schedule);
schedule();

