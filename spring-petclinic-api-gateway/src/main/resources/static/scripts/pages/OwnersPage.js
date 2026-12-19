import { computed, ref } from 'vue';

import { ApiError, request, requireArray } from '../api/client.js';
import { useRequest } from '../utils/useRequest.js';

const OWNERS_URL = '/api/customer/owners';

export const OwnersPage = {
    setup() {
        const owners = ref([]);
        const query = ref('');
        const submittedTerm = ref('');
        const searchError = ref('');
        // True once the user has submitted the search form on this visit (an empty search counts).
        const searchPerformed = ref(false);
        const state = useRequest(async ({ signal }) => {
            searchError.value = '';
            const term = submittedTerm.value;
            const url = term ? `${OWNERS_URL}?lastName=${encodeURIComponent(term)}` : OWNERS_URL;
            try {
                owners.value = requireArray(await request(url, { signal }), 'Owners could not be loaded.');
            } catch (error) {
                if (error instanceof ApiError && error.status === 400) {
                    searchError.value = 'Search term must be 30 characters or fewer.';
                    return;
                }
                throw error;
            }
        });

        const showNoOwnersMessage = computed(() =>
            searchPerformed.value
            && !state.loading.value
            && !state.failed.value
            && !searchError.value
            && owners.value.length === 0
        );

        function search() {
            submittedTerm.value = query.value.trim();
            searchPerformed.value = true;
            state.reload();
        }

        return {
            query,
            owners,
            searchError,
            showNoOwnersMessage,
            search,
            loading: state.loading,
            failed: state.failed,
            failure: state.failure
        };
    },
    template: `
        <section>
            <loading-spinner v-if="loading"></loading-spinner>
            <load-failure v-else-if="failed" :error="failure" resource="Owner data"></load-failure>
            <div v-else>
                <h2>Owners</h2>
                <form class="mb-4" style="max-width: 20em; margin-top: 2em;" @submit.prevent="search">
                    <div class="mb-3">
                        <label for="owner-query">Last name</label>
                        <input id="owner-query" v-model="query" class="form-control" name="query" maxlength="30">
                        <div v-if="searchError" class="text-danger">{{ searchError }}</div>
                    </div>
                    <button type="submit" class="btn btn-primary">Search</button>
                </form>
                <table class="table table-striped">
                    <thead>
                        <tr>
                            <th>Name</th>
                            <th>Address</th>
                            <th class="d-none d-md-table-cell">City</th>
                            <th>Telephone</th>
                            <th class="d-none d-md-table-cell">Pets</th>
                        </tr>
                    </thead>
                    <tbody>
                        <tr v-if="showNoOwnersMessage">
                            <td colspan="5">No owners found</td>
                        </tr>
                        <tr v-for="owner in owners" :key="owner.id">
                            <td>
                                <router-link :to="'/owners/details/' + owner.id">
                                    {{ owner.firstName }} {{ owner.lastName }}
                                </router-link>
                            </td>
                            <td>{{ owner.address }}</td>
                            <td class="d-none d-md-table-cell">{{ owner.city }}</td>
                            <td>{{ owner.telephone }}</td>
                            <td class="d-none d-md-table-cell">
                                {{ owner.pets.map(function (pet) { return pet.name; }).join(', ') }}
                            </td>
                        </tr>
                    </tbody>
                </table>
            </div>
        </section>
    `
};
