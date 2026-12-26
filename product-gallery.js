const gallery = document.querySelector(".detail-gallery");
const detailImage = gallery.querySelector(".detail-image img");
const galleryControls = [...gallery.querySelectorAll(".gallery-prev, .gallery-next, .gallery-count, .gallery-thumbs")];
const [galleryPrev, galleryNext, galleryCount, galleryThumbs] = galleryControls;
const count = Number(gallery.dataset.photoCount);
const firstExtra = Number(gallery.dataset.firstExtra || 2);
const extraPhotos = gallery.dataset.extraPhotos
  ? gallery.dataset.extraPhotos.split(",").filter(Boolean)
  : Array.from({ length: count - 1 }, (_, index) => {
      const number = String(index + firstExtra).padStart(2, "0");
      return "/images/gallery/" + gallery.dataset.product + "/" + number + ".jpg";
    });
const activeGallery = {
  photos: [detailImage.src, ...extraPhotos],
  name: document.querySelector("#detail-title").textContent,
  index: 0,
  pageStart: -1
};

function showGalleryPhoto(index) {
  const { photos, name } = activeGallery;
  const total = photos.length;
  const current = (index + total) % total;
  activeGallery.index = current;
  detailImage.src = photos[current];
  detailImage.alt = name + " 사진 " + (current + 1);
  galleryCount.textContent = (current + 1) + " / " + total;

  const pageStart = Math.floor(current / 5) * 5;
  if (pageStart !== activeGallery.pageStart) {
    activeGallery.pageStart = pageStart;
    galleryThumbs.replaceChildren(...photos.slice(pageStart, pageStart + 5).map((src, offset) => {
      const position = pageStart + offset;
      const button = document.createElement("button");
      const thumbnail = document.createElement("img");
      button.type = "button";
      button.setAttribute("aria-label", "사진 " + (position + 1) + " 보기");
      thumbnail.src = src;
      thumbnail.alt = "";
      thumbnail.decoding = "async";
      button.append(thumbnail);
      button.addEventListener("click", () => showGalleryPhoto(position));
      return button;
    }));
  }
  [...galleryThumbs.children].forEach((button, offset) => {
    button.setAttribute("aria-pressed", String(pageStart + offset === current));
  });
}

galleryPrev.addEventListener("click", () => showGalleryPhoto(activeGallery.index - 1));
galleryNext.addEventListener("click", () => showGalleryPhoto(activeGallery.index + 1));

for (const control of galleryControls) control.hidden = false;
showGalleryPhoto(0);

