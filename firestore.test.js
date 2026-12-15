const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_seller_1";
const BOB_UID = "bob_buyer_2";
const CHARLIE_UID = "charlie_other_3";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(msOffset = 5000) {
  return new Date(Date.now() - msOffset);
}

function futureDate() {
  return new Date(Date.now() + 60000);
}

function buildUcListingPayload(sellerId = ALICE_UID, status = "ACTIVE") {
  const ts = pastDate(10000);
  return {
    sellerId,
    sellerName: "Ahmet UC",
    listingType: "UC_PACK",
    title: "660 UC Royale Pass Paketi",
    description: "Oyunçy ID bilen 5 minutda gowşuryş.",
    priceTry: 185.0,
    ucAmount: 660,
    serverRegion: "GLOBAL",
    deliverySpeed: "INSTANT",
    accountLevel: 0,
    mythicCount: 0,
    rankTier: "",
    highlightSkins: [],
    customImages: [],
    showcaseImageKey: "uc_crate",
    status,
    stockCount: 25,
    createdAt: ts,
    updatedAt: ts,
  };
}

function buildObzorListingPayload(sellerId = ALICE_UID) {
  const ts = pastDate(10000);
  return {
    sellerId,
    sellerName: "Ahmet UC",
    listingType: "OBZOR",
    title: "76 Lv Fatih + M416 Buz Diýary Lv.7",
    description: "Arassa ýeke bag hasap.",
    priceTry: 2450.0,
    ucAmount: 180,
    serverRegion: "TR",
    deliverySpeed: "MANUAL",
    accountLevel: 76,
    mythicCount: 34,
    rankTier: "Fatih",
    highlightSkins: ["M416 Buz Lv.7", "Firawun Seti"],
    customImages: ["data:image/jpeg;base64,/9j/4AAQSkZJRgABAQAAAQABAAD/2wBDAA=="],
    showcaseImageKey: "obzor_glacier",
    status: "ACTIVE",
    stockCount: 1,
    createdAt: ts,
    updatedAt: ts,
  };
}

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("listings").where("status", "==", "ACTIVE").get());
  await assertFails(unauthDb.collection("orders").where("buyerId", "==", BOB_UID).get());
  await assertFails(unauthDb.collection("reviews").where("rating", ">=", 1).get());
  await assertFails(
    unauthDb.collection("listings").doc("listing_unauth").set(buildUcListingPayload())
  );
});

test("UserProfile & Favorites: owner isolation and schema enforcement", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate(10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Ahmet UC",
      sellerTag: "@ahmet_uc",
      pubgPlayerId: "5123456789",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Ahmet Pro UC",
      sellerTag: "@ahmet_pro",
      pubgPlayerId: "5987654321",
      updatedAt: pastDate(1000),
    })
  );

  // Favorites: Bob can bookmark and list his favorites
  await assertSucceeds(
    bobDb.collection("users").doc(BOB_UID).collection("favorites").doc("obzor_1").set({
      listingId: "obzor_1",
      createdAt: ts,
    })
  );
  await assertSucceeds(bobDb.collection("users").doc(BOB_UID).collection("favorites").get());

  // Cross-user favorite read/write rejected
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("favorites").get());
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("favorites").doc("obzor_2").set({
      listingId: "obzor_2",
      createdAt: ts,
    })
  );
  await assertSucceeds(
    bobDb.collection("users").doc(BOB_UID).collection("favorites").doc("obzor_1").delete()
  );

  // Cross-user profile read & write rejected
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      displayName: "Hacked",
      updatedAt: pastDate(500),
    })
  );

  // Future timestamp rejected
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Bob",
      sellerTag: "@bob",
      pubgPlayerId: "",
      createdAt: futureDate(),
      updatedAt: futureDate(),
    })
  );
});

test("Listings: seller creates UC & Obzor with customImages, updates own, cannot tamper others", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("listings").doc("uc_660").set(buildUcListingPayload(ALICE_UID, "ACTIVE"))
  );
  await assertSucceeds(
    aliceDb.collection("listings").doc("obzor_1").set(buildObzorListingPayload(ALICE_UID))
  );

  // Reject >3 customImages
  await assertFails(
    aliceDb.collection("listings").doc("obzor_too_many").set({
      ...buildObzorListingPayload(ALICE_UID),
      customImages: ["a", "b", "c", "d"],
    })
  );

  // @DocumentId `id` field inside payload must fail
  await assertFails(
    aliceDb.collection("listings").doc("uc_bad").set({
      ...buildUcListingPayload(ALICE_UID, "ACTIVE"),
      id: "uc_bad",
    })
  );

  // Partial update by seller succeeds
  await assertSucceeds(
    aliceDb.collection("listings").doc("uc_660").update({
      priceTry: 179.0,
      status: "PAUSED",
      updatedAt: pastDate(500),
    })
  );

  // Bob cannot update or delete Alice's listing
  await assertFails(
    bobDb.collection("listings").doc("obzor_1").update({
      priceTry: 1.0,
      updatedAt: pastDate(500),
    })
  );
  await assertFails(bobDb.collection("listings").doc("obzor_1").delete());

  // Filtered queries matching Kotlin repository succeed
  await assertSucceeds(bobDb.collection("listings").where("status", "==", "ACTIVE").get());
  await assertSucceeds(aliceDb.collection("listings").where("sellerId", "==", ALICE_UID).get());

  // Unfiltered collection scan by Bob fails because Alice has a PAUSED listing
  await assertFails(bobDb.collection("listings").get());
});

test("Orders, Order Chat Messages, and Seller Reviews workflow & security bounds", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const adminDb = context.firestore();
    await adminDb.collection("listings").doc("uc_660").set(buildUcListingPayload(ALICE_UID, "ACTIVE"));
    await adminDb.collection("listings").doc("uc_paused").set(buildUcListingPayload(ALICE_UID, "PAUSED"));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const ts = pastDate(8000);

  const validOrderPayload = {
    buyerId: BOB_UID,
    buyerName: "Bob Oýunçy",
    sellerId: ALICE_UID,
    sellerName: "Ahmet UC",
    listingId: "uc_660",
    listingTitle: "660 UC Royale Pass Paketi",
    listingType: "UC_PACK",
    ucAmount: 660,
    quantity: 1,
    totalPriceTry: 185.0,
    pubgPlayerId: "5123456789",
    buyerNote: "Çalt ýüklemegiňizi haýyş edýärin",
    deliveryInfo: "",
    status: "PENDING",
    createdAt: ts,
    updatedAt: ts,
  };

  // Buyer creates order on ACTIVE listing
  await assertSucceeds(bobDb.collection("orders").doc("order_1").set(validOrderPayload));

  // Seller cannot buy own listing
  await assertFails(
    aliceDb.collection("orders").doc("order_self").set({
      ...validOrderPayload,
      buyerId: ALICE_UID,
    })
  );

  // Cannot order a PAUSED listing
  await assertFails(
    bobDb.collection("orders").doc("order_paused").set({
      ...validOrderPayload,
      listingId: "uc_paused",
    })
  );

  // Order Chat: Buyer & Seller can exchange messages; Charlie cannot read or write
  await assertSucceeds(
    bobDb.collection("orders").doc("order_1").collection("messages").doc("msg_1").set({
      orderId: "order_1",
      senderId: BOB_UID,
      senderName: "Bob Oýunçy",
      memberUids: [BOB_UID, ALICE_UID],
      text: "Salam, ID dogrymy?",
      createdAt: pastDate(4000),
    })
  );
  await assertSucceeds(
    aliceDb.collection("orders").doc("order_1").collection("messages").doc("msg_2").set({
      orderId: "order_1",
      senderId: ALICE_UID,
      senderName: "Ahmet UC",
      memberUids: [BOB_UID, ALICE_UID],
      text: "Hawa, 2 minutda ýükleýärin!",
      createdAt: pastDate(3500),
    })
  );
  await assertSucceeds(
    bobDb.collection("orders").doc("order_1").collection("messages").where("memberUids", "array-contains", BOB_UID).get()
  );
  await assertFails(
    charlieDb.collection("orders").doc("order_1").collection("messages").doc("msg_1").get()
  );
  await assertFails(
    charlieDb.collection("orders").doc("order_1").collection("messages").get()
  );
  await assertFails(
    charlieDb.collection("orders").doc("order_1").collection("messages").where("memberUids", "array-contains", BOB_UID).get()
  );
  await assertFails(
    charlieDb.collection("orders").doc("order_1").collection("messages").doc("msg_bad").set({
      orderId: "order_1",
      senderId: CHARLIE_UID,
      senderName: "Charlie",
      memberUids: [BOB_UID, ALICE_UID, CHARLIE_UID],
      text: "Spoof",
      createdAt: pastDate(3000),
    })
  );

  // Cannot review a PENDING order
  const validReview = {
    orderId: "order_1",
    listingId: "uc_660",
    listingTitle: "660 UC Royale Pass Paketi",
    buyerId: BOB_UID,
    buyerName: "Bob Oýunçy",
    sellerId: ALICE_UID,
    rating: 5,
    comment: "Örän çalt we ygtybarly satyjy!",
    createdAt: pastDate(200),
  };
  await assertFails(bobDb.collection("reviews").doc("order_1").set(validReview));

  // Seller moves to PROCESSING then DELIVERED, Buyer confirms COMPLETED
  await assertSucceeds(
    aliceDb.collection("orders").doc("order_1").update({
      status: "PROCESSING",
      deliveryInfo: "Işe alyndy",
      updatedAt: pastDate(2000),
    })
  );
  await assertSucceeds(
    aliceDb.collection("orders").doc("order_1").update({
      status: "DELIVERED",
      deliveryInfo: "660 UC ugradyldy",
      updatedAt: pastDate(1000),
    })
  );
  await assertSucceeds(
    bobDb.collection("orders").doc("order_1").update({
      status: "COMPLETED",
      updatedAt: pastDate(500),
    })
  );

  // Buyer can submit 1 review after COMPLETED
  await assertSucceeds(bobDb.collection("reviews").doc("order_1").set(validReview));
  await assertSucceeds(aliceDb.collection("reviews").where("rating", ">=", 1).get());

  // Seller cannot review self, Charlie cannot review Bob's order, reviews are immutable
  await assertFails(
    aliceDb.collection("reviews").doc("order_1").update({
      rating: 1,
    })
  );
  await assertFails(
    charlieDb.collection("reviews").doc("order_1_fake").set({
      ...validReview,
      orderId: "order_1_fake",
      buyerId: CHARLIE_UID,
    })
  );

  // Terminal order state locking
  await assertFails(
    aliceDb.collection("orders").doc("order_1").update({
      status: "CANCELLED",
      deliveryInfo: "Ýatyr",
      updatedAt: pastDate(100),
    })
  );
  await assertFails(bobDb.collection("orders").doc("order_1").delete());
});
