# Java Concurrency (Thread) & JDBC DAO Case Study

Aplikasi desktop berbasis **Java Swing** ini mengimplementasikan pemrograman konkuren (**Multithreading**) dan konektivitas database (**JDBC**) dengan pola desain **DAO (Data Access Object)**. Tujuannya adalah menjalankan operasi **CRUD** (Create, Read, Update, Delete) pada database **MySQL** secara asinkron agar antarmuka pengguna (GUI) tetap responsif dan tidak membeku (*freeze*) saat proses database berlangsung.

## Penjelasan Cara Kerja Kode

Pada aplikasi Swing, seluruh komponen antarmuka berjalan di satu thread khusus yang disebut **Event Dispatch Thread (EDT)**. Jika query database dijalankan langsung di dalam EDT, jendela aplikasi akan terasa macet hingga proses selesai.

Untuk menjaga responsivitas UI, alur kerja program ini memisahkan tugas berat ke thread latar belakang dan mengembalikan pembaruan tampilan ke EDT:

* **Respons awal di EDT (`ProductFrame.java`)**: Saat tombol **Save Product** atau **Delete Selected** diklik, tombol langsung dinonaktifkan (`setEnabled(false)`) dan label status diubah menjadi `"Saving..."` atau `"Deleting..."` agar pengguna mendapat umpan balik langsung serta mencegah klik ganda.
* **Eksekusi database di background thread (`ExecutorService`)**: Proses koneksi dan query database dikirim ke *worker thread* melalui `Executors.newSingleThreadExecutor()`, sehingga EDT tetap bebas menangani interaksi pengguna.
* **Pembaruan UI lewat `SwingUtilities.invokeLater`**: Setelah operasi database selesai, perubahan komponen Swing seperti mengisi ulang `JTable`, mengosongkan *form*, memperbarui status, dan mengaktifkan kembali tombol dikirim kembali ke EDT menggunakan `SwingUtilities.invokeLater(...)`.

Pemisahan logika tampilan dan logika akses data dilakukan dengan membagi kode ke dalam beberapa kelas utama yang saling bekerja sama:

* **`Database.java`**: Mengatur koneksi JDBC ke database MySQL (`java_thread_db`) melalui `DriverManager.getConnection()`.
* **`Product.java`**: Merepresentasikan entitas atau model data produk yang berisi atribut `id`, `name`, `price`, dan `stock`.
* **`ProductDao.java`**: Menangani operasi CRUD menggunakan `PreparedStatement` untuk parameterisasi query yang aman, `ResultSet` untuk membaca hasil query `SELECT`, serta transaksi database (`setAutoCommit(false)`, `commit()`, dan `rollback()`) agar perubahan data tetap konsisten jika terjadi kegagalan.

## Persiapan dan Cara Menjalankan

Pastikan **JDK** (versi 17 atau lebih baru), server **MySQL** (misalnya dari Laragon), dan file driver **`mysql-connector-j-*.jar`** sudah tersedia sebelum menjalankan program.

Sebelum menjalankan aplikasi, buat database dan tabel `product` di MySQL dengan perintah berikut:

```sql
CREATE DATABASE IF NOT EXISTS java_thread_db;
USE java_thread_db;

CREATE TABLE IF NOT EXISTS product (
    id INT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    price DOUBLE NOT NULL,
    stock INT NOT NULL DEFAULT 0
);