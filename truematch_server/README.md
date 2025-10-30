# 🧮 Truematch Server — Score Calculation Module

This directory (`truematch_server/`) contains the **server-side code** responsible for calculating and managing user scores within the Truematch system.  
It includes several Jupyter notebooks that perform data handling, Firestore operations, and final score calculations.

> ⚠️ **Only run `score_calculations.ipynb`** — this is the main notebook.  
> The other notebooks are supporting utilities used internally.

---

## 🚀 Main Notebook to Run

### `score_calculations.ipynb`
This is the **core notebook** that performs the complete scoring process.  
It loads necessary data, runs calculations, and outputs or uploads the final results.

**✅ This is the only notebook you need to execute.**

---

## ⚙️ Supporting Notebooks (Do Not Run Directly)

### `fake_testing_data.ipynb`
- Generates **synthetic testing data** for development and validation.  
- Allows you to test the scoring workflow without needing real user data.  
- Useful for internal debugging and QA purposes.

### `firestore_user_operations.ipynb`
- Manages **Firestore user operations**, including:
  - Fetching user information
  - Updating or writing user scores
- This notebook’s functions are **imported or referenced by** the main `score_calculations.ipynb`.  
- It should **not** be executed on its own.

---

## 🧰 Requirements

- **Python 3.8+**
- **Jupyter Notebook**
- Recommended Python libraries:
  - `pandas`
  - `numpy`
  - `firebase_admin`
  - `datetime`
  - `os`, `json`, etc.

Install dependencies (if a requirements file exists):

```bash
pip install -r requirements.txt
