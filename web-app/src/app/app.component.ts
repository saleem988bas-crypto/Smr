import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { IonicModule } from '@ionic/angular';
import { initializeApp } from 'firebase/app';
import { getFirestore, collection, addDoc, onSnapshot, updateDoc, deleteDoc, doc, setDoc, serverTimestamp } from 'firebase/firestore';

// Initialize Firebase (replace with your Firebase config or environment)
const firebaseConfig = {
  apiKey: "AIzaSyDzrwv06jy_SXVS2_XAIwfnh3Fph-cH9G0",
  authDomain: "gen-lang-client-0919573089.firebaseapp.com",
  projectId: "gen-lang-client-0919573089",
  storageBucket: "gen-lang-client-0919573089.firebasestorage.app",
  messagingSenderId: "728431052343",
  appId: "1:728431052343:web:smrdrycoconut"
};

const app = initializeApp(firebaseConfig);
const db = getFirestore(app);

const VILLAGES = [
  "Pattikonda Town (HQ)", "Chinna Hulthi", "Pedda Hulthi", "Jonnagiri", 
  "Pernallur", "Virupapuram", "Devanagudi", "Buradagunta", "Kallumudi", "Gandlapalli"
];

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [CommonModule, FormsModule, IonicModule],
  template: `
    <ion-app>
      <ion-header>
        <ion-toolbar color="primary">
          <ion-title>SMR Dry Coconut Wholesale</ion-title>
          <ion-buttons slot="end">
            <ion-button (click)="openPriceModal()">
              <ion-icon name="cash-outline" slot="start"></ion-icon>
              Rate: ₹{{currentPricePerBag}}/bag
            </ion-button>
          </ion-buttons>
        </ion-toolbar>
      </ion-header>

      <ion-content class="ion-padding">
        <!-- Market Price Banner -->
        <ion-card color="light" class="ion-margin-bottom" (click)="openPriceModal()" style="cursor: pointer;">
          <ion-card-content>
            <div style="display: flex; justify-content: space-between; align-items: center;">
              <div>
                <h2>Today's Market Rate</h2>
                <p style="font-size: 18px; font-weight: bold; color: var(--ion-color-primary);">₹{{currentPricePerBag}} per Bag (50 coconuts)</p>
                <p style="font-size: 12px; color: gray;">Retail single piece rate: ₹{{ (currentPricePerBag / 50).toFixed(2) }}</p>
              </div>
              <ion-button fill="outline" size="small">Update Rate</ion-button>
            </div>
          </ion-card-content>
        </ion-card>

        <!-- Summary Metrics -->
        <ion-grid>
          <ion-row>
            <ion-col size="4">
              <ion-card color="secondary">
                <ion-card-content class="ion-text-center">
                  <h3>Orders</h3>
                  <h2>{{orders.length}}</h2>
                </ion-card-content>
              </ion-card>
            </ion-col>
            <ion-col size="4">
              <ion-card color="tertiary">
                <ion-card-content class="ion-text-center">
                  <h3>Total Bags</h3>
                  <h2>{{totalBags}}</h2>
                </ion-card-content>
              </ion-card>
            </ion-col>
            <ion-col size="4">
              <ion-card color="success">
                <ion-card-content class="ion-text-center">
                  <h3>Revenue</h3>
                  <h2>₹{{totalRevenue}}</h2>
                </ion-card-content>
              </ion-card>
            </ion-col>
          </ion-row>
        </ion-grid>

        <!-- Segment Tabs -->
        <ion-segment [(ngModel)]="activeTab" class="ion-margin-bottom">
          <ion-segment-button value="orders">Orders</ion-segment-button>
          <ion-segment-button value="roadmap">Village Roadmap</ion-segment-button>
          <ion-segment-button value="qr">QR & Web Link</ion-segment-button>
        </ion-segment>

        <!-- TAB 1: ORDERS -->
        <div *ngIf="activeTab === 'orders'">
          <ion-button expand="block" color="primary" class="ion-margin-bottom" (click)="openOrderModal = true">
            <ion-icon name="add-circle-outline" slot="start"></ion-icon>
            Book New Dry Coconut Order
          </ion-button>

          <ion-list>
            <ion-card *ngFor="let order of orders">
              <ion-card-header>
                <div style="display: flex; justify-content: space-between; align-items: center;">
                  <ion-card-title>{{order.shopName}}</ion-card-title>
                  <ion-badge [color]="order.status === 'Delivered' ? 'success' : order.status === 'Dispatched' ? 'warning' : 'danger'">
                    {{order.status}}
                  </ion-badge>
                </div>
                <ion-card-subtitle>{{order.villageName}} | Owner: {{order.ownerName}}</ion-card-subtitle>
              </ion-card-header>
              <ion-card-content>
                <p><strong>Quantity:</strong> {{order.bagCount}} Bags ({{order.coconutCount} pcs)</p>
                <p><strong>Total Cost:</strong> ₹{{order.totalPrice}} (₹{{order.pricePerBag}}/bag)</p>
                <p><strong>Delivery Address:</strong> {{order.deliveryAddress}}</p>
                <p><strong>Contact:</strong> {{order.contactNumber}}</p>

                <div style="display: flex; gap: 8px; margin-top: 12px;">
                  <ion-button size="small" fill="outline" *ngIf="order.status === 'Pending'" (click)="updateStatus(order.id, 'Dispatched')">Dispatch</ion-button>
                  <ion-button size="small" color="success" *ngIf="order.status === 'Dispatched'" (click)="updateStatus(order.id, 'Delivered')">Deliver</ion-button>
                  <ion-button size="small" color="danger" fill="clear" (click)="deleteOrder(order.id)">Delete</ion-button>
                  <ion-button size="small" color="tertiary" (click)="sendWhatsApp(order)">WhatsApp Alert</ion-button>
                </div>
              </ion-card-content>
            </ion-card>
          </ion-list>
        </div>

        <!-- TAB 2: ROADMAP -->
        <div *ngIf="activeTab === 'roadmap'">
          <h3>Pattikonda Mandal Village Delivery Roadmap</h3>
          <ion-card *ngFor="let village of villages">
            <ion-card-header>
              <ion-card-title>{{village}}</ion-card-title>
            </ion-card-header>
            <ion-card-content>
              <div *ngFor="let ord of getVillageOrders(village)">
                <p>• <strong>{{ord.shopName}}</strong> - {{ord.bagCount}} Bags (₹{{ord.totalPrice}}) - Status: {{ord.status}}</p>
              </div>
              <p *ngIf="getVillageOrders(village).length === 0" style="color: gray;">No active orders in this village.</p>
            </ion-card-content>
          </ion-card>
        </div>

        <!-- TAB 3: QR & WEB LINK -->
        <div *ngIf="activeTab === 'qr'" class="ion-text-center ion-padding">
          <ion-icon name="qr-code-outline" style="font-size: 100px; color: var(--ion-color-primary);"></ion-icon>
          <h2>Instant Mobile QR Booking Link</h2>
          <p>Share this link with village shops across Pattikonda mandal for instant direct ordering:</p>
          <ion-item class="ion-margin-bottom">
            <ion-input readonly value="https://smr-dry-coconut-wholesale.in"></ion-input>
          </ion-item>
          <ion-button expand="block" color="success" (click)="shareWebLink()">
            <ion-icon name="share-social-outline" slot="start"></ion-icon>
            Share Link via WhatsApp
          </ion-button>
        </div>

        <!-- NEW ORDER MODAL -->
        <ion-modal [isOpen]="openOrderModal" (didDismiss)="openOrderModal = false">
          <ng-template>
            <ion-header>
              <ion-toolbar color="primary">
                <ion-title>Book Dry Coconut Order</ion-title>
                <ion-buttons slot="end">
                  <ion-button (click)="openOrderModal = false">Cancel</ion-button>
                </ion-buttons>
              </ion-toolbar>
            </ion-header>
            <ion-content class="ion-padding">
              <ion-item>
                <ion-input label="Retail Shop Name" labelPlacement="stacked" [(ngModel)]="newOrder.shopName" placeholder="Enter shop name"></ion-input>
              </ion-item>
              <ion-item>
                <ion-select label="Pattikonda Mandal Village" labelPlacement="stacked" [(ngModel)]="newOrder.villageName">
                  <ion-select-option *ngFor="let v of villages" [value]="v">{{v}}</ion-select-option>
                </ion-select>
              </ion-item>
              <ion-item>
                <ion-input label="Shop Owner Name" labelPlacement="stacked" [(ngModel)]="newOrder.ownerName" placeholder="Owner name"></ion-input>
              </ion-item>
              <ion-item>
                <ion-input label="Contact Phone Number" labelPlacement="stacked" type="tel" [(ngModel)]="newOrder.contactNumber" placeholder="Phone number"></ion-input>
              </ion-item>
              <ion-item>
                <ion-input label="Number of Bags (1 Bag = 50 Coconuts)" labelPlacement="stacked" type="number" [(ngModel)]="newOrder.bagCount"></ion-input>
              </ion-item>
              <p class="ion-padding-start" style="color: var(--ion-color-primary); font-weight: bold;">
                Total Coconuts: {{newOrder.bagCount * 50}} pcs | Total Cost: ₹{{newOrder.bagCount * currentPricePerBag}}
              </p>
              <ion-item>
                <ion-textarea label="Delivery Address / Landmark" labelPlacement="stacked" [(ngModel)]="newOrder.deliveryAddress" placeholder="Enter street / landmark"></ion-textarea>
              </ion-item>
              <ion-button expand="block" color="primary" class="ion-margin-top" (click)="saveOrder()">
                Confirm Order Booking
              </ion-button>
            </ion-content>
          </ng-template>
        </ion-modal>

        <!-- UPDATE PRICE MODAL -->
        <ion-modal [isOpen]="openPriceModalFlag" (didDismiss)="openPriceModalFlag = false">
          <ng-template>
            <ion-header>
              <ion-toolbar color="primary">
                <ion-title>Update Daily Market Price</ion-title>
                <ion-buttons slot="end">
                  <ion-button (click)="openPriceModalFlag = false">Close</ion-button>
                </ion-buttons>
              </ion-toolbar>
            </ion-header>
            <ion-content class="ion-padding">
              <ion-item>
                <ion-input label="Wholesale Price per Bag (₹)" labelPlacement="stacked" type="number" [(ngModel)]="inputPricePerBag"></ion-input>
              </ion-item>
              <p class="ion-padding-start">Retail Single Coconut Rate: ₹{{ (inputPricePerBag / 50).toFixed(2) }}</p>
              <ion-button expand="block" color="primary" class="ion-margin-top" (click)="saveMarketPrice()">
                Save Market Price
              </ion-button>
            </ion-content>
          </ng-template>
        </ion-modal>
      </ion-content>
    </ion-app>
  `
})
export class AppComponent implements OnInit {
  activeTab = 'orders';
  orders: any[] = [];
  villages = VILLAGES;
  currentPricePerBag = 1450;
  
  openOrderModal = false;
  openPriceModalFlag = false;
  inputPricePerBag = 1450;

  newOrder = {
    shopName: '',
    villageName: VILLAGES[0],
    ownerName: '',
    contactNumber: '',
    bagCount: 2,
    deliveryAddress: ''
  };

  ngOnInit() {
    // Real-time Firestore sync for orders
    onSnapshot(collection(db, 'orders'), (snapshot) => {
      this.orders = snapshot.docs.map(doc => ({ id: doc.id, ...doc.data() }));
    });

    // Real-time Firestore sync for market price
    onSnapshot(doc(db, 'settings', 'market_prices'), (docSnap) => {
      if (docSnap.exists()) {
        const data = docSnap.data();
        if (data && data['pricePerBag']) {
          this.currentPricePerBag = data['pricePerBag'];
          this.inputPricePerBag = this.currentPricePerBag;
        }
      }
    });
  }

  get totalBags() {
    return this.orders.reduce((sum, o) => sum + (o.bagCount || 0), 0);
  }

  get totalRevenue() {
    return this.orders.reduce((sum, o) => sum + (o.totalPrice || 0), 0);
  }

  getVillageOrders(village: string) {
    return this.orders.filter(o => o.villageName?.includes(village));
  }

  async saveOrder() {
    if (!this.newOrder.shopName || !this.newOrder.ownerName || !this.newOrder.contactNumber) {
      alert('Please fill all required fields.');
      return;
    }
    const coconutCount = this.newOrder.bagCount * 50;
    const totalPrice = this.newOrder.bagCount * this.currentPricePerBag;

    try {
      await addDoc(collection(db, 'orders'), {
        ...this.newOrder,
        coconutCount,
        pricePerBag: this.currentPricePerBag,
        totalPrice,
        status: 'Pending',
        createdAt: serverTimestamp()
      });
      this.openOrderModal = false;
      this.newOrder = { shopName: '', villageName: VILLAGES[0], ownerName: '', contactNumber: '', bagCount: 2, deliveryAddress: '' };
    } catch (e) {
      console.error(e);
      alert('Failed to save order');
    }
  }

  async updateStatus(id: string, status: string) {
    await updateDoc(doc(db, 'orders', id), { status });
  }

  async deleteOrder(id: string) {
    if (confirm('Are you sure you want to delete this order?')) {
      await deleteDoc(doc(db, 'orders', id));
    }
  }

  async saveMarketPrice() {
    await setDoc(doc(db, 'settings', 'market_prices'), {
      pricePerBag: this.inputPricePerBag,
      updatedAt: serverTimestamp()
    });
    this.openPriceModalFlag = false;
  }

  openPriceModal() {
    this.inputPricePerBag = this.currentPricePerBag;
    this.openPriceModalFlag = true;
  }

  sendWhatsApp(order: any) {
    const text = `SMR Dry Coconut Wholesale Alert: Order for ${order.shopName} (${order.villageName}) is [${order.status}]. Qty: ${order.bagCount} Bags (${order.coconutCount} pcs @ ₹${order.pricePerBag}/bag). Total: ₹${order.totalPrice}. Thank you!`;
    window.open(`https://api.whatsapp.com/send?phone=${order.contactNumber}&text=${encodeURIComponent(text)}`, '_blank');
  }

  shareWebLink() {
    const text = 'Book SMR Dry Coconut online for Pattikonda mandal delivery: https://smr-dry-coconut-wholesale.in';
    window.open(`https://api.whatsapp.com/send?text=${encodeURIComponent(text)}`, '_blank');
  }
}
